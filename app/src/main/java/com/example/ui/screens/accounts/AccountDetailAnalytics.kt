package com.example.ui.screens.accounts

import android.content.Context
import android.content.Intent
import android.graphics.pdf.PdfDocument
import android.graphics.Paint
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AppLanguage
import com.example.data.model.TransactionType
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.bentoCardDepth
import com.example.ui.components.TranslucentCard
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class AccountFlowStats(
    val inThisMonth: Double,
    val outThisMonth: Double,
    val last90DaysNet: Double,
    val dailyBalances90d: List<Double>
)

fun computeAccountFlowStats(
    account: AccountEntity,
    accountTxs: List<TransactionEntity>,
    nowMillis: Long = System.currentTimeMillis()
): AccountFlowStats {
    val monthCal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val monthStartMillis = monthCal.timeInMillis

    var inThisMonth = 0.0
    var outThisMonth = 0.0
    var last90Net = 0.0

    val todayEndCal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
    val todayEndMillis = todayEndCal.timeInMillis
    val dayMillis = TimeUnit.DAYS.toMillis(1)
    val start90Millis = todayEndMillis - (89L * dayMillis)

    // Group net delta per day index [0..89], where 89 = today, 0 = 89 days ago
    val dailyNet = DoubleArray(90)

    accountTxs.forEach { tx ->
        val incoming = tx.type == TransactionType.INCOME ||
            (tx.type == TransactionType.TRANSFER && tx.toAccountId == account.id) ||
            (tx.type == TransactionType.CC_PAYMENT && tx.toAccountId == account.id)
        val outgoing = tx.type == TransactionType.EXPENSE ||
            (tx.type == TransactionType.TRANSFER && tx.accountId == account.id) ||
            (tx.type == TransactionType.CC_PAYMENT && tx.accountId == account.id)

        val signedAmount = when {
            incoming && !outgoing -> tx.amount
            outgoing && !incoming -> -tx.amount
            else -> 0.0
        }

        if (tx.timestamp >= monthStartMillis) {
            if (signedAmount > 0) inThisMonth += signedAmount
            else if (signedAmount < 0) outThisMonth += abs(signedAmount)
        }

        if (tx.timestamp in start90Millis..todayEndMillis) {
            last90Net += signedAmount
            val daysAgo = ((todayEndMillis - tx.timestamp) / dayMillis).toInt().coerceIn(0, 89)
            val dayIndex = 89 - daysAgo
            dailyNet[dayIndex] += signedAmount
        }
    }

    // Reconstruct historical end-of-day balance backwards from current account.balance
    val balances = DoubleArray(90)
    var running = account.balance
    for (dayIndex in 89 downTo 0) {
        balances[dayIndex] = running
        running -= dailyNet[dayIndex]
    }

    return AccountFlowStats(
        inThisMonth = inThisMonth,
        outThisMonth = outThisMonth,
        last90DaysNet = last90Net,
        dailyBalances90d = balances.toList()
    )
}

@Composable
fun AccountQuickActionBar(
    isCreditCard: Boolean,
    language: AppLanguage,
    onAddClick: () -> Unit,
    onTransferClick: () -> Unit,
    onPayBillClick: () -> Unit,
    onStatementClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(if (isCreditCard) 8.dp else 10.dp)
    ) {
        AccountQuickActionPill(
            icon = Icons.Rounded.Add,
            label = AppStrings.t("quick_add", language),
            onClick = onAddClick,
            modifier = Modifier
                .weight(if (isCreditCard) 0.88f else 1f)
                .testTag("account_quick_add_pill"),
            accentColor = MaterialTheme.colorScheme.primary,
            isCompact = isCreditCard
        )

        if (isCreditCard) {
            AccountQuickActionPill(
                icon = Icons.Rounded.CreditCard,
                label = AppStrings.t("pay_bill", language),
                onClick = onPayBillClick,
                modifier = Modifier
                    .weight(0.96f)
                    .testTag("account_pay_bill_pill"),
                accentColor = MaterialTheme.colorScheme.primary,
                isCompact = true
            )
            AccountQuickActionPill(
                icon = Icons.Rounded.ReceiptLong,
                label = AppStrings.t("statement_label", language),
                onClick = onStatementClick,
                modifier = Modifier
                    .weight(1.16f)
                    .testTag("account_statement_pill"),
                accentColor = MaterialTheme.colorScheme.onSurface,
                isCompact = true
            )
        } else {
            AccountQuickActionPill(
                icon = Icons.Rounded.SwapHoriz,
                label = AppStrings.t("transfer_label", language),
                onClick = onTransferClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("account_quick_transfer_pill"),
                accentColor = MaterialTheme.colorScheme.onSurface,
                isCompact = false
            )
        }
    }
}

@Composable
private fun AccountQuickActionPill(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val pillShape = RoundedCornerShape(16.dp)
    val pillBg = BentoCardDefaults.containerColor(isDark)
    val pillModifier = modifier
        .height(48.dp)
        .bentoCardDepth(shape = pillShape, isDarkTheme = isDark)
        .clickable(onClick = onClick)

    Surface(
        modifier = pillModifier,
        shape = pillShape,
        color = pillBg,
        border = BentoCardDefaults.borderStroke(isDark),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isCompact) 8.dp else 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
            )
            Spacer(modifier = Modifier.width(if (isCompact) 5.dp else 6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (isCompact) 12.5.sp else 13.5.sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AccountMonthlyFlowSparklineCard(
    stats: AccountFlowStats,
    currencySymbol: String,
    language: AppLanguage,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardBg = if (isDark) Color(0xFF192234) else Color.White
    val emerald = semanticIncomeColor(isDark)
    val coral = semanticExpenseColor(isDark)
    val mutedText = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)

    val netPrefix = if (stats.last90DaysNet >= 0.0) "+" else "-"
    val netColor = if (stats.last90DaysNet > 0.0) emerald else if (stats.last90DaysNet < 0.0) coral else MaterialTheme.colorScheme.onSurface
    val lineColor = if (stats.last90DaysNet >= 0.0) emerald else coral

    TranslucentCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("account_monthly_flow_sparkline_card"),
        cornerRadius = BentoCardDefaults.CornerRadius,
        isDarkTheme = isDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // 3-Column Summary Row: IN THIS MONTH | OUT THIS MONTH | LAST 90 DAYS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.t("in_this_month", language),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = mutedText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "+${CurrencyFormatter.format(stats.inThisMonth, currencySymbol, language = language)}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = emerald,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = AppStrings.t("out_this_month", language),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = mutedText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "-${CurrencyFormatter.format(stats.outThisMonth, currencySymbol, language = language)}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = coral,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = AppStrings.t("last_90_days", language),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = mutedText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$netPrefix${CurrencyFormatter.format(abs(stats.last90DaysNet), currencySymbol, language = language)}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = netColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Smooth Canvas Sparkline Chart (90-day balance progression)
            val points = remember(stats.dailyBalances90d) {
                // Downsample 90 days into 18 smooth checkpoints (every 5 days + final today point)
                val raw = stats.dailyBalances90d
                if (raw.size <= 2) raw
                else {
                    val sampled = mutableListOf<Double>()
                    var i = 0
                    while (i < raw.size - 1) {
                        sampled.add(raw[i])
                        i += 5
                    }
                    sampled.add(raw.last())
                    sampled
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f || points.isEmpty()) return@Canvas

                    val padTop = 8.dp.toPx()
                    val padBottom = 8.dp.toPx()
                    val padEnd = 6.dp.toPx()
                    val chartH = (h - padTop - padBottom).coerceAtLeast(1f)
                    val chartW = (w - padEnd).coerceAtLeast(1f)

                    val minVal = points.minOrNull() ?: 0.0
                    val maxVal = points.maxOrNull() ?: 0.0
                    val span = (maxVal - minVal)

                    val coords = points.mapIndexed { idx, v ->
                        val x = if (points.size == 1) chartW else (idx.toFloat() / (points.size - 1)) * chartW
                        val y = if (span < 0.001) {
                            padTop + chartH * 0.5f
                        } else {
                            val norm = ((v - minVal) / span).toFloat().coerceIn(0f, 1f)
                            padTop + chartH * (1f - norm)
                        }
                        Offset(x, y)
                    }

                    val strokePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 0 until coords.size - 1) {
                            val p0 = coords[i]
                            val p1 = coords[i + 1]
                            val midX = (p0.x + p1.x) * 0.5f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(strokePath)
                        lineTo(coords.last().x, h)
                        lineTo(coords.first().x, h)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = if (isDark) 0.24f else 0.18f),
                                lineColor.copy(alpha = 0.01f)
                            ),
                            startY = 0f,
                            endY = h
                        )
                    )

                    drawPath(
                        path = strokePath,
                        color = lineColor,
                        style = Stroke(
                            width = 2.4.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    val lastPt = coords.last()
                    drawCircle(
                        color = lineColor.copy(alpha = 0.22f),
                        radius = 7.dp.toPx(),
                        center = lastPt
                    )
                    drawCircle(
                        color = lineColor,
                        radius = 3.5.dp.toPx(),
                        center = lastPt
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = AppStrings.t("ninety_days_ago", language),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = mutedText,
                        fontSize = 10.5.sp
                    )
                )
                Text(
                    text = AppStrings.t("today_label", language),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = mutedText,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.5.sp
                    )
                )
            }
        }
    }
}

@Composable
fun AccountEntriesSummaryRow(
    filteredTxs: List<TransactionEntity>,
    accountId: String,
    currencySymbol: String,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val emerald = if (isDark) Color(0xFF34D399) else Color(0xFF059669)
    val coral = if (isDark) Color(0xFFFB7185) else Color(0xFFDC2626)

    val (periodInflow, periodOutflow) = remember(filteredTxs, accountId) {
        var inflow = 0.0
        var outflow = 0.0
        filteredTxs.forEach { tx ->
            val delta = com.example.data.repository.CardLedgerHelper.computeSignedTxDelta(tx, accountId)
            when {
                delta > com.example.data.repository.CardLedgerHelper.LEDGER_EPSILON -> inflow += delta
                delta < -com.example.data.repository.CardLedgerHelper.LEDGER_EPSILON -> outflow += abs(delta)
            }
        }
        com.example.data.repository.CardLedgerHelper.normalizeMoney(inflow) to
            com.example.data.repository.CardLedgerHelper.normalizeMoney(outflow)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 4.dp)
            .testTag("account_entries_summary_row"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = AppStrings.t("date_details_header", language),
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.52f),
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                fontSize = 10.5.sp
            )
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (periodInflow > 0.0 || periodOutflow == 0.0) {
                Text(
                    text = "+${CurrencyFormatter.format(periodInflow, currencySymbol, language = language)}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = emerald,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            if (periodOutflow > 0.0 || periodInflow == 0.0) {
                Text(
                    text = "-${CurrencyFormatter.format(periodOutflow, currencySymbol, language = language)}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = coral,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}

fun shareCreditCardStatement(
    context: Context,
    account: AccountEntity,
    cycle: BillingCycleOption,
    accountTxs: List<TransactionEntity>,
    currencySymbol: String,
    language: AppLanguage
) {
    val isBn = language == AppLanguage.BANGLA
    try {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            textSize = 20f
            isFakeBoldText = true
            color = AndroidColor.parseColor("#0F172A")
        }
        val subtitlePaint = Paint().apply {
            textSize = 12f
            color = AndroidColor.parseColor("#64748B")
        }
        val headerPaint = Paint().apply {
            textSize = 14f
            isFakeBoldText = true
            color = AndroidColor.parseColor("#4F46E5")
        }
        val textPaint = Paint().apply {
            textSize = 11f
            color = AndroidColor.parseColor("#1E293B")
        }
        val linePaint = Paint().apply {
            color = AndroidColor.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        var y = 45f
        canvas.drawText("Hishabpati — Credit Card Statement", 40f, y, titlePaint)
        y += 22f
        val maskedNumber = account.accountNumberLast4.takeLast(4).let { if (it.isNotBlank()) "•••• $it" else "•••• 0000" }
        canvas.drawText("Account: ${account.name} ($maskedNumber)", 40f, y, subtitlePaint)
        y += 18f
        val cycleDisplay = if (cycle.dateRange.isNotBlank()) "${cycle.label} (${cycle.dateRange})" else cycle.label
        canvas.drawText("Billing Cycle: $cycleDisplay", 40f, y, subtitlePaint)
        y += 14f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 24f

        // Summary Box
        canvas.drawText(if (isBn) "স্টেটমেন্ট সারসংক্ষেপ" else "Statement Summary", 40f, y, headerPaint)
        y += 20f
        canvas.drawText("${if (isBn) "মোট স্টেটমেন্ট" else "Statement Total"}: ${CurrencyFormatter.format(cycle.statementTotal, currencySymbol, language = language)}", 50f, y, textPaint)
        y += 18f
        canvas.drawText("${if (isBn) "বকেয়া স্টেটমেন্ট" else "Remaining Due"}: ${CurrencyFormatter.format(cycle.remainingDue, currencySymbol, language = language)}", 50f, y, textPaint)
        y += 18f
        if (cycle.paidAmount > CREDIT_CARD_DUE_THRESHOLD) {
            canvas.drawText("${if (isBn) "পরিশোধিত" else "Payments Applied"}: ${CurrencyFormatter.format(cycle.paidAmount, currencySymbol, language = language)}", 50f, y, textPaint)
            y += 18f
        }
        if (cycle.creditsApplied > CREDIT_CARD_DUE_THRESHOLD) {
            canvas.drawText("${if (isBn) "ক্রেডিট প্রয়োগ" else "Credits Applied"}: -${CurrencyFormatter.format(cycle.creditsApplied, currencySymbol, language = language)}", 50f, y, textPaint)
            y += 18f
        }
        if (cycle.refundsApplied > CREDIT_CARD_DUE_THRESHOLD) {
            canvas.drawText("${if (isBn) "রিফান্ড / রিভার্সাল" else "Refunds / Reversals"}: -${CurrencyFormatter.format(cycle.refundsApplied, currencySymbol, language = language)}", 50f, y, textPaint)
            y += 18f
        }
        canvas.drawText("${if (isBn) "পরিশোধের তারিখ" else "Due Date"}: ${cycle.dueDate}", 50f, y, textPaint)
        y += 18f
        canvas.drawText("${if (isBn) "সাইকেল খরচ" else "Total Cycle Spend"}: ${CurrencyFormatter.format(cycle.cycleSpend, currencySymbol, language = language)}", 50f, y, textPaint)
        y += 18f
        val statusText = when {
            cycle.isPaid -> if (isBn) "পরিশোধিত" else "Paid"
            cycle.isOverdue -> if (isBn) "বকেয়া (মেয়াদ উত্তীর্ণ)" else "Overdue"
            cycle.isPartial -> if (isBn) "আংশিক পরিশোধিত" else "Partial"
            else -> if (isBn) "প্রদেয়" else "Due"
        }
        canvas.drawText("${if (isBn) "অবস্থা" else "Status"}: $statusText", 50f, y, textPaint)
        y += 30f

        // Transactions Table Header
        canvas.drawText(if (isBn) "সাইকেল লেনদেন" else "Cycle Transactions", 40f, y, headerPaint)
        y += 20f
        canvas.drawText(if (isBn) "তারিখ" else "Date", 40f, y, textPaint)
        canvas.drawText(if (isBn) "বিবরণ" else "Description", 150f, y, textPaint)
        canvas.drawText(if (isBn) "পরিমাণ" else "Amount", 460f, y, textPaint)
        y += 6f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 18f

        val cycleScopedTxs = if (cycle.startMillis > 0L && cycle.endMillis >= cycle.startMillis) {
            accountTxs.filter { it.timestamp in cycle.startMillis..cycle.endMillis }
        } else {
            accountTxs
        }
        val displayTxs = cycleScopedTxs.take(22)
        if (displayTxs.isEmpty()) {
            canvas.drawText(if (isBn) "কোনো লেনদেন পাওয়া যায়নি" else "No transactions found in this cycle", 40f, y, textPaint)
        } else {
            for (tx in displayTxs) {
                if (y > 780f) break
                val dateStr = DateFormatter.formatDateGroup(tx.timestamp, language)
                val desc = tx.title.ifBlank { tx.category }
                val isIncoming = (tx.type == TransactionType.INCOME && tx.accountId == account.id && tx.amount >= 0.0) ||
                    (tx.type == TransactionType.BORROW && tx.accountId == account.id && tx.amount >= 0.0) ||
                    (tx.type == TransactionType.EXPENSE && tx.accountId == account.id && tx.amount < 0.0) ||
                    (tx.type == TransactionType.TRANSFER && tx.toAccountId == account.id && tx.accountId != account.id) ||
                    (tx.type == TransactionType.CC_PAYMENT && tx.toAccountId == account.id && tx.accountId != account.id)
                val sign = if (isIncoming) "+" else "-"
                val amtStr = "$sign${CurrencyFormatter.format(abs(tx.amount), currencySymbol, language = language)}"

                canvas.drawText(dateStr, 40f, y, textPaint)
                canvas.drawText(desc.take(35), 150f, y, textPaint)
                canvas.drawText(amtStr, 460f, y, textPaint)
                y += 18f
            }
        }

        pdfDocument.finishPage(page)

        val dir = File(context.cacheDir, "statements")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "statement_${account.id}_${System.currentTimeMillis()}.pdf")
        val outputStream = FileOutputStream(file)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
        outputStream.close()

        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${account.name} Statement — ${cycle.label}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, AppStrings.t("share_statement", language)))
    } catch (e: Exception) {
        Toast.makeText(context, "Could not generate PDF statement: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}

const val CREDIT_CARD_DUE_THRESHOLD = 0.01

private data class BillingDayMonth(
    val day: Int,
    val monthZeroBased: Int?
)

private fun normalizeBillingDigits(input: String): String {
    if (input.isEmpty()) return input
    val sb = StringBuilder(input.length)
    for (ch in input) {
        sb.append(
            when (ch) {
                in '০'..'৯' -> ('0'.code + (ch.code - '০'.code)).toChar()
                else -> ch
            }
        )
    }
    return sb.toString()
}

private fun extractBillingDayAndMonth(raw: String?, defaultDay: Int): BillingDayMonth {
    val safeDefault = defaultDay.coerceIn(1, 31)
    val normalized = normalizeBillingDigits(raw.orEmpty()).trim()
    if (normalized.isEmpty()) return BillingDayMonth(safeDefault, null)

    val isoMatch = Regex("^(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})$").find(normalized)
    if (isoMatch != null) {
        val parsedMonth = isoMatch.groupValues[2].toIntOrNull()?.takeIf { it in 1..12 }?.minus(1)
        val parsedDay = isoMatch.groupValues[3].toIntOrNull()?.takeIf { it in 1..31 }
        if (parsedDay != null) return BillingDayMonth(parsedDay, parsedMonth)
    }

    val patterns = listOf(
        "d-MMM-yyyy",
        "dd-MMM-yyyy",
        "d-MMM-yy",
        "dd-MMM-yy",
        "d-MMMM-yyyy",
        "d-MMMM-yy",
        "d MMM yyyy",
        "d MMM yy",
        "d MMMM yyyy",
        "d MMMM yy",
        "d-MMM",
        "d MMM",
        "d MMMM",
        "dd/MM/yyyy",
        "d/M/yyyy",
        "dd-MM-yyyy",
        "d-M-yyyy",
        "dd-MM-yy",
        "d-M-yy",
        "MMM d, yyyy",
        "MMM d"
    )
    for (pattern in patterns) {
        try {
            val sdf = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
            val date = sdf.parse(normalized)
            if (date != null) {
                val cal = Calendar.getInstance().apply { time = date }
                return BillingDayMonth(
                    day = cal.get(Calendar.DAY_OF_MONTH).coerceIn(1, 31),
                    monthZeroBased = cal.get(Calendar.MONTH)
                )
            }
        } catch (_: Exception) {
            // Try next format
        }
    }

    val dayToken = Regex("\\d+")
        .findAll(normalized)
        .mapNotNull { match ->
            val token = match.value
            if (token.length <= 2) token.toIntOrNull()?.takeIf { it in 1..31 } else null
        }
        .firstOrNull()
    return BillingDayMonth(dayToken ?: safeDefault, null)
}

fun extractBillingDayOfMonth(raw: String?, defaultDay: Int): Int {
    return extractBillingDayAndMonth(raw = raw, defaultDay = defaultDay).day
}

private fun buildClampedMonthDayCalendar(
    base: Calendar,
    monthOffset: Int,
    targetDay: Int,
    endOfDay: Boolean
): Calendar {
    return (base.clone() as Calendar).apply {
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, monthOffset)
        val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
        set(Calendar.DAY_OF_MONTH, targetDay.coerceIn(1, maxDay))
        if (endOfDay) {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        } else {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
}

fun computeLatestClosedCycleEndMillis(
    billDay: Int,
    nowMillis: Long = System.currentTimeMillis()
): Long {
    val safeBillDay = billDay.coerceIn(1, 31)
    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val clampedCurrentMonthBillDay = safeBillDay.coerceIn(1, nowCal.getActualMaximum(Calendar.DAY_OF_MONTH))
    val latestClosedEndCal = if (nowCal.get(Calendar.DAY_OF_MONTH) < clampedCurrentMonthBillDay) {
        buildClampedMonthDayCalendar(nowCal, monthOffset = -1, targetDay = safeBillDay, endOfDay = true)
    } else {
        buildClampedMonthDayCalendar(nowCal, monthOffset = 0, targetDay = safeBillDay, endOfDay = true)
    }
    return latestClosedEndCal.timeInMillis
}

data class CreditCardLedgerSummary(
    val cycles: List<BillingCycleOption>,
    val unbilledSpend: Double,
    val grossUnbilledSpend: Double,
    val unbilledRefunds: Double,
    val statementRemainingTotal: Double,
    val totalDue: Double,
    val creditSpent: Double,
    val creditSurplus: Double,
    val creditLimit: Double,
    val availableCredit: Double,
    val utilizationRatio: Double,
    val utilizationPercent: Int,
    val totalPaid: Double,
    val totalExpenses: Double,
    val overdueCycle: BillingCycleOption?,
    val lastPaymentTx: TransactionEntity?,
    val totalRefunds: Double = 0.0,
    val postClosePayments: Double = 0.0
)

/**
 * Formats credit card utilization percentage without truncating small positive ratios
 * (e.g., 0.98% renders as "1.0%" and 0.52% renders as "0.5%" instead of "0%").
 */
fun formatCreditUtilizationPercent(
    utilizationRatio: Double,
    language: AppLanguage = AppLanguage.ENGLISH,
    clampAtHundred: Boolean = true
): String {
    val safeRatio = when {
        !utilizationRatio.isFinite() -> 0.0
        clampAtHundred -> utilizationRatio.coerceIn(0.0, 1.0)
        else -> utilizationRatio.coerceAtLeast(0.0)
    }
    val pct = safeRatio * 100.0
    val raw = when {
        pct <= 0.0001 -> "0%"
        pct < 0.1 -> "<0.1%"
        pct < 1.0 -> String.format(Locale.US, "%.1f%%", pct)
        pct < 10.0 -> {
            val rounded1 = kotlin.math.round(pct * 10.0) / 10.0
            if (rounded1 % 1.0 == 0.0) "${rounded1.toInt()}%" else String.format(Locale.US, "%.1f%%", rounded1)
        }
        else -> {
            val roundedInt = kotlin.math.round(pct).toInt()
            "${if (clampAtHundred) roundedInt.coerceIn(0, 100) else roundedInt.coerceAtLeast(0)}%"
        }
    }
    return CurrencyFormatter.localizeDigits(raw, language)
}

internal fun creditCardChargeAmount(tx: TransactionEntity, accountId: String): Double {
    if (!tx.amount.isFinite()) return 0.0
    return when {
        tx.type == TransactionType.EXPENSE && tx.accountId == accountId && tx.amount > 0.0 -> tx.amount
        tx.type == TransactionType.LEND && tx.accountId == accountId && tx.amount > 0.0 -> tx.amount
        tx.type == TransactionType.TRANSFER && tx.accountId == accountId && tx.toAccountId != accountId && tx.amount > 0.0 -> tx.amount
        tx.type == TransactionType.CC_PAYMENT && tx.accountId == accountId && tx.toAccountId != accountId && tx.amount > 0.0 -> tx.amount
        tx.type == TransactionType.INCOME && tx.accountId == accountId && tx.amount < 0.0 -> abs(tx.amount)
        tx.type == TransactionType.BORROW && tx.accountId == accountId && tx.amount < 0.0 -> abs(tx.amount)
        else -> 0.0
    }
}

internal fun isCreditCardChargeTx(tx: TransactionEntity, accountId: String): Boolean {
    return creditCardChargeAmount(tx, accountId) > 0.0
}

internal fun isCreditCardPaymentTx(tx: TransactionEntity, accountId: String): Boolean {
    if (!tx.amount.isFinite() || tx.amount <= 0.0) return false
    return (tx.type == TransactionType.CC_PAYMENT && tx.toAccountId == accountId && tx.accountId != accountId) ||
        (tx.type == TransactionType.TRANSFER && tx.toAccountId == accountId && tx.accountId != accountId)
}

internal fun creditCardRefundAmount(tx: TransactionEntity, accountId: String): Double {
    if (!tx.amount.isFinite()) return 0.0
    return when {
        tx.type == TransactionType.INCOME && tx.accountId == accountId && tx.amount > 0.0 -> tx.amount
        tx.type == TransactionType.BORROW && tx.accountId == accountId && tx.amount > 0.0 -> tx.amount
        tx.type == TransactionType.EXPENSE && tx.accountId == accountId && tx.amount < 0.0 -> abs(tx.amount)
        else -> 0.0
    }
}

/**
 * Single source of truth for Credit Card Details, Credit Utilization, Billing Cycles,
 * Unbilled Spend, Summary Pills, Overdue Banner, Pay Bill sheet, and PDF Statement exports.
 *
 * Standard formulas (derived directly from live persisted transactions):
 * - outstanding = sum(cardExpenses) - sum(cardPayments) - sum(cardRefunds)
 * - due         = outstanding.coerceAtLeast(0.0)
 * - available   = (creditLimit - due).coerceAtLeast(0.0) when creditLimit > 0
 * - utilization = if (creditLimit > 0) due / creditLimit else 0.0
 * - Per-cycle: cycleSpend, cyclePayments, cycleRefunds, and lastPaymentTx scoped strictly to [startMillis, endMillis]
 * - unbilled: exact sum of card expenses strictly after the latest closed statement date
 */
fun reconcileCreditCardLedger(
    account: AccountEntity,
    accountTxs: List<TransactionEntity>,
    nowMillis: Long = System.currentTimeMillis(),
    cycleCount: Int = 4
): CreditCardLedgerSummary {
    val count = cycleCount.coerceAtLeast(1)
    val billParsed = extractBillingDayAndMonth(account.billingDate, defaultDay = 20)
    val dueParsed = extractBillingDayAndMonth(account.paymentDueDate, defaultDay = 10)
    val billDay = billParsed.day
    val dueDay = dueParsed.day
    val dueMonthOffset = if (billParsed.monthZeroBased != null && dueParsed.monthZeroBased != null) {
        val monthDiff = ((dueParsed.monthZeroBased - billParsed.monthZeroBased) + 12) % 12
        when {
            monthDiff == 0 && dueDay > billDay -> 0
            monthDiff == 0 && dueDay <= billDay -> 1
            monthDiff in 1..2 -> monthDiff
            else -> if (dueDay > billDay) 0 else 1
        }
    } else {
        if (dueDay > billDay) 0 else 1
    }

    val latestClosedEndMillis = computeLatestClosedCycleEndMillis(billDay = billDay, nowMillis = nowMillis)
    val latestClosedEndCal = Calendar.getInstance().apply { timeInMillis = latestClosedEndMillis }

    val charges = accountTxs.mapNotNull { tx ->
        val amt = creditCardChargeAmount(tx, account.id)
        if (amt > 0.0) tx to amt else null
    }
    val payments = accountTxs.filter { isCreditCardPaymentTx(it, account.id) }
    val refunds = accountTxs.mapNotNull { tx ->
        val amt = creditCardRefundAmount(tx, account.id)
        if (amt > 0.0) tx to amt else null
    }

    val totalExpenses = com.example.data.repository.CardLedgerHelper.normalizeMoney(
        charges.sumOf { it.second }
    ).coerceAtLeast(0.0)
    // Strictly separate actual card bill payments (CC_PAYMENT / incoming TRANSFER)
    // from INCOME/reversal refunds so Income never inflates Paid or Last paid.
    val totalPayments = com.example.data.repository.CardLedgerHelper.normalizeMoney(
        payments.sumOf { it.amount }
    ).coerceAtLeast(0.0)
    val totalRefunds = com.example.data.repository.CardLedgerHelper.normalizeMoney(
        refunds.sumOf { it.second }
    ).coerceAtLeast(0.0)

    val rawOutstanding = com.example.data.repository.CardLedgerHelper.normalizeMoney(
        totalExpenses - totalPayments - totalRefunds
    )
    val due = rawOutstanding.coerceAtLeast(0.0)
    val creditSurplus = (-rawOutstanding).coerceAtLeast(0.0)

    // Never fabricate a hardcoded credit limit when the account has no configured limit.
    val rawCreditLimit = if (account.creditLimit.isFinite() && account.creditLimit > 0.0) {
        com.example.data.repository.CardLedgerHelper.normalizeMoney(account.creditLimit)
    } else {
        0.0
    }
    val availableCredit = if (rawCreditLimit > 0.0) {
        com.example.data.repository.CardLedgerHelper.normalizeMoney(
            (rawCreditLimit - due).coerceAtLeast(0.0)
        )
    } else {
        0.0
    }
    val utilizationRatio = if (rawCreditLimit > 0.0) (due / rawCreditLimit).coerceIn(0.0, 1.0) else 0.0
    val utilizationPercent = kotlin.math.round(utilizationRatio * 100.0).toInt().coerceIn(0, 100)

    val monthFormat = SimpleDateFormat("MMM yyyy", Locale.US)
    val dayFormat = SimpleDateFormat("d MMM", Locale.US)
    val fullDateFormat = SimpleDateFormat("d MMM yyyy", Locale.US)

    val resolvedCycles = (0 until count).map { i ->
        val endCal = buildClampedMonthDayCalendar(latestClosedEndCal, monthOffset = -i, targetDay = billDay, endOfDay = true)
        val prevEndCal = buildClampedMonthDayCalendar(endCal, monthOffset = -1, targetDay = billDay, endOfDay = true)
        val startCal = (prevEndCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val startMillis = startCal.timeInMillis
        val endMillis = endCal.timeInMillis

        val dueCal = buildClampedMonthDayCalendar(endCal, monthOffset = dueMonthOffset, targetDay = dueDay, endOfDay = true)
        val dueDateStr = fullDateFormat.format(dueCal.time)
        val dueEndMillis = dueCal.timeInMillis

        val cycleSpend = com.example.data.repository.CardLedgerHelper.normalizeMoney(
            charges.filter { (tx, _) -> tx.timestamp in startMillis..endMillis }.sumOf { it.second }
        ).coerceAtLeast(0.0)
        val cycleRefunds = com.example.data.repository.CardLedgerHelper.normalizeMoney(
            refunds.filter { (tx, _) -> tx.timestamp in startMillis..endMillis }.sumOf { it.second }
        ).coerceAtLeast(0.0)
        val cyclePaymentTxs = payments.filter { it.timestamp in startMillis..endMillis }
        val cyclePayments = com.example.data.repository.CardLedgerHelper.normalizeMoney(
            cyclePaymentTxs.sumOf { it.amount }
        ).coerceAtLeast(0.0)
        val cycleLastPayment = cyclePaymentTxs.maxByOrNull { it.timestamp }

        val statementTotal = com.example.data.repository.CardLedgerHelper.normalizeMoney(
            (cycleSpend - cycleRefunds).coerceAtLeast(0.0)
        )
        val remainingDue = com.example.data.repository.CardLedgerHelper.normalizeMoney(
            (statementTotal - cyclePayments).coerceAtLeast(0.0)
        )
        val isClosed = nowMillis > endMillis
        val isPaid = remainingDue <= CREDIT_CARD_DUE_THRESHOLD
        val cycleIsPastDue = isClosed && nowMillis > dueEndMillis
        val settledAfterClose = if (cycleIsPastDue && !isPaid) {
            val settlementEndMillis = buildClampedMonthDayCalendar(
                endCal,
                monthOffset = dueMonthOffset + 1,
                targetDay = dueDay,
                endOfDay = true
            ).timeInMillis.coerceAtMost(nowMillis)
            val laterPayments = payments
                .filter { it.timestamp in (endMillis + 1)..settlementEndMillis }
                .sumOf { it.amount }
            due <= CREDIT_CARD_DUE_THRESHOLD || laterPayments >= remainingDue - CREDIT_CARD_DUE_THRESHOLD
        } else {
            false
        }
        val isOverdue = cycleIsPastDue && !isPaid && !settledAfterClose
        val isPartial = !isPaid &&
            cyclePayments > CREDIT_CARD_DUE_THRESHOLD &&
            remainingDue > CREDIT_CARD_DUE_THRESHOLD

        BillingCycleOption(
            id = "cycle_$i",
            label = monthFormat.format(endCal.time),
            dateRange = "${dayFormat.format(startCal.time)} - ${dayFormat.format(endCal.time)}",
            billAmount = statementTotal,
            remainingDue = if (isPaid) 0.0 else remainingDue,
            paidAmount = cyclePayments,
            isPaid = isPaid,
            isOverdue = isOverdue,
            dueDate = dueDateStr,
            dueEndMillis = dueEndMillis,
            cycleSpend = cycleSpend,
            minPayment = 0.0,
            apr = "—",
            refundsApplied = cycleRefunds,
            statementTotal = statementTotal,
            carryoverCreditIn = 0.0,
            carryoverCreditOut = 0.0,
            creditsApplied = 0.0,
            isPartial = isPartial,
            startMillis = startMillis,
            endMillis = endMillis,
            lastPaymentTx = cycleLastPayment
        )
    }

    val unbilledSpend = com.example.data.repository.CardLedgerHelper.normalizeMoney(
        charges.filter { (tx, _) -> tx.timestamp > latestClosedEndMillis }.sumOf { it.second }
    ).coerceAtLeast(0.0)
    val unbilledRefunds = com.example.data.repository.CardLedgerHelper.normalizeMoney(
        refunds.filter { (tx, _) -> tx.timestamp > latestClosedEndMillis }.sumOf { it.second }
    ).coerceAtLeast(0.0)
    val postClosePayments = com.example.data.repository.CardLedgerHelper.normalizeMoney(
        payments.filter { it.timestamp > latestClosedEndMillis }.sumOf { it.amount }
    ).coerceAtLeast(0.0)
    val finalStatementRemaining = com.example.data.repository.CardLedgerHelper.normalizeMoney(
        resolvedCycles.sumOf { it.remainingDue.coerceAtLeast(0.0) }
    )
    val overdueCycle = resolvedCycles.firstOrNull { it.isOverdue }
    val lastPaymentTx = payments.maxByOrNull { it.timestamp }

    return CreditCardLedgerSummary(
        cycles = resolvedCycles,
        unbilledSpend = unbilledSpend,
        grossUnbilledSpend = unbilledSpend,
        unbilledRefunds = unbilledRefunds,
        statementRemainingTotal = finalStatementRemaining,
        totalDue = due,
        creditSpent = due,
        creditSurplus = creditSurplus,
        creditLimit = rawCreditLimit,
        availableCredit = availableCredit,
        utilizationRatio = utilizationRatio,
        utilizationPercent = utilizationPercent,
        totalPaid = totalPayments,
        totalExpenses = totalExpenses,
        overdueCycle = overdueCycle,
        lastPaymentTx = lastPaymentTx,
        totalRefunds = totalRefunds,
        postClosePayments = postClosePayments
    )
}

/**
 * Computes reconciled credit-card outstanding balances (`totalDue`) keyed by account ID,
 * matching AccountDetailScreen's exact transaction scope and ledger math so Home,
 * Accounts, and Detail always show the same card balance.
 */
fun computeReconciledCreditCardBalances(
    accounts: List<AccountEntity>,
    transactions: List<TransactionEntity>,
    nowMillis: Long = System.currentTimeMillis()
): Map<String, Double> {
    val creditCards = accounts.filter { it.type == com.example.data.model.AccountType.CREDIT_CARD }
    if (creditCards.isEmpty()) return emptyMap()
    return creditCards.associate { acc ->
        val cardTxs = transactions.filter { tx ->
            tx.accountId == acc.id ||
                ((tx.type == TransactionType.TRANSFER || tx.type == TransactionType.CC_PAYMENT) &&
                    tx.toAccountId == acc.id)
        }
        acc.id to reconcileCreditCardLedger(
            account = acc,
            accountTxs = cardTxs,
            nowMillis = nowMillis
        ).totalDue
    }
}

fun computeUnbilledCreditCardSpend(
    accountId: String,
    accountTxs: List<TransactionEntity>,
    billDay: Int,
    nowMillis: Long = System.currentTimeMillis()
): Double {
    val latestBillMillis = computeLatestClosedCycleEndMillis(billDay = billDay, nowMillis = nowMillis)
    return accountTxs.filter { it.timestamp > latestBillMillis }
        .sumOf { creditCardChargeAmount(it, accountId) }
        .let { com.example.data.repository.CardLedgerHelper.normalizeMoney(it).coerceAtLeast(0.0) }
}

/**
 * Returns the exact post-statement unbilled card spend since the latest closed statement date
 * (no carryover or credit offset deductions).
 */
fun computeNetUnbilledCreditCardSpend(
    account: AccountEntity,
    accountTxs: List<TransactionEntity>,
    billDay: Int,
    closedCycles: List<BillingCycleOption>,
    nowMillis: Long = System.currentTimeMillis(),
    cycleCount: Int = 4
): Double {
    return reconcileCreditCardLedger(
        account = account,
        accountTxs = accountTxs,
        nowMillis = nowMillis,
        cycleCount = cycleCount
    ).unbilledSpend
}

fun computeCreditCardBillingCycles(
    account: AccountEntity,
    accountTxs: List<TransactionEntity>,
    nowMillis: Long = System.currentTimeMillis(),
    cycleCount: Int = 4
): List<BillingCycleOption> {
    return reconcileCreditCardLedger(
        account = account,
        accountTxs = accountTxs,
        nowMillis = nowMillis,
        cycleCount = cycleCount
    ).cycles
}
