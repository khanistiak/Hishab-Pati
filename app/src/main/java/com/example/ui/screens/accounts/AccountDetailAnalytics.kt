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
            val safeAmt = if (tx.amount.isFinite()) tx.amount else 0.0
            val isIncoming = tx.type == TransactionType.INCOME ||
                (tx.type == TransactionType.TRANSFER && tx.toAccountId == accountId) ||
                (tx.type == TransactionType.CC_PAYMENT && tx.toAccountId == accountId)
            if (isIncoming) inflow += safeAmt else outflow += safeAmt
        }
        inflow to outflow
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
        canvas.drawText("${if (isBn) "স্টেটমেন্ট বিল" else "Statement Bill"}: ${CurrencyFormatter.format(cycle.billAmount, currencySymbol, language = language)}", 50f, y, textPaint)
        y += 18f
        canvas.drawText("${if (isBn) "পরিশোধের তারিখ" else "Due Date"}: ${cycle.dueDate}", 50f, y, textPaint)
        y += 18f
        canvas.drawText("${if (isBn) "সাইকেল খরচ" else "Total Cycle Spend"}: ${CurrencyFormatter.format(cycle.cycleSpend, currencySymbol, language = language)}", 50f, y, textPaint)
        y += 18f
        val statusText = when {
            cycle.isPaid -> if (isBn) "পরিশোধিত" else "Paid"
            cycle.isOverdue -> if (isBn) "বকেয়া (মেয়াদ উত্তীর্ণ)" else "Overdue"
            else -> if (isBn) "বকেয়া" else "Due"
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

        val displayTxs = accountTxs.take(22)
        if (displayTxs.isEmpty()) {
            canvas.drawText(if (isBn) "কোনো লেনদেন পাওয়া যায়নি" else "No transactions found in this cycle", 40f, y, textPaint)
        } else {
            for (tx in displayTxs) {
                if (y > 780f) break
                val dateStr = DateFormatter.formatDateGroup(tx.timestamp, language)
                val desc = tx.title.ifBlank { tx.category }
                val sign = if (tx.type == TransactionType.INCOME ||
                    (tx.type == TransactionType.TRANSFER && tx.toAccountId == account.id) ||
                    (tx.type == TransactionType.CC_PAYMENT && tx.toAccountId == account.id)
                ) "+" else "-"
                val amtStr = "$sign${CurrencyFormatter.format(tx.amount, currencySymbol, language = language)}"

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
        "d MMM yyyy",
        "d MMMM yyyy",
        "d MMM",
        "d MMMM",
        "dd/MM/yyyy",
        "d/M/yyyy",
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

fun computeUnbilledCreditCardSpend(
    accountId: String,
    accountTxs: List<TransactionEntity>,
    billDay: Int,
    nowMillis: Long = System.currentTimeMillis()
): Double {
    val latestBillMillis = computeLatestClosedCycleEndMillis(billDay = billDay, nowMillis = nowMillis)
    return accountTxs.filter { tx ->
        tx.amount.isFinite() &&
            tx.amount > 0.0 &&
            (tx.type == TransactionType.EXPENSE || (tx.type == TransactionType.TRANSFER && tx.accountId == accountId)) &&
            tx.timestamp > latestBillMillis
    }.sumOf { it.amount }
}

/**
 * Returns the net remaining unbilled balance for the current open credit card cycle
 * after subtracting surplus payments (advance/partial payments, transfers in, or refunds)
 * that remain once closed billing cycles are covered via FIFO reconciliation.
 */
fun computeNetUnbilledCreditCardSpend(
    account: AccountEntity,
    accountTxs: List<TransactionEntity>,
    billDay: Int,
    closedCycles: List<BillingCycleOption>,
    nowMillis: Long = System.currentTimeMillis(),
    cycleCount: Int = 4
): Double {
    val grossUnbilled = computeUnbilledCreditCardSpend(
        accountId = account.id,
        accountTxs = accountTxs,
        billDay = billDay,
        nowMillis = nowMillis
    )
    if (grossUnbilled <= 0.0) return 0.0

    val safeBalance = if (account.balance.isFinite()) account.balance else 0.0
    val totalCardDebt = if (safeBalance < 0.0) abs(safeBalance) else 0.0
    if (totalCardDebt <= 0.0) return 0.0

    val latestClosedEndMillis = computeLatestClosedCycleEndMillis(billDay = billDay, nowMillis = nowMillis)
    val latestClosedEndCal = Calendar.getInstance().apply { timeInMillis = latestClosedEndMillis }
    val oldestStartCal = buildClampedMonthDayCalendar(
        latestClosedEndCal,
        monthOffset = -cycleCount.coerceAtLeast(1),
        targetDay = billDay,
        endOfDay = true
    ).apply {
        add(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val oldestStartMillis = oldestStartCal.timeInMillis

    val priorCharges = accountTxs.filter { tx ->
        tx.amount.isFinite() &&
            tx.amount > 0.0 &&
            (tx.type == TransactionType.EXPENSE || (tx.type == TransactionType.TRANSFER && tx.accountId == account.id)) &&
            tx.timestamp < oldestStartMillis
    }.sumOf { it.amount }

    val allPayments = accountTxs.filter { tx ->
        tx.amount.isFinite() &&
            tx.amount > 0.0 &&
            ((tx.type == TransactionType.CC_PAYMENT && tx.toAccountId == account.id) ||
                (tx.type == TransactionType.TRANSFER && tx.toAccountId == account.id) ||
                (tx.type == TransactionType.INCOME && tx.accountId == account.id))
    }

    val priorPayments = allPayments.filter { it.timestamp < oldestStartMillis }.sumOf { it.amount }
    val priorSurplus = (priorPayments - priorCharges).coerceAtLeast(0.0)
    val windowPayments = allPayments.filter { it.timestamp >= oldestStartMillis }.sumOf { it.amount }
    val closedBillTotal = closedCycles.sumOf { it.billAmount.coerceAtLeast(0.0) }
    val unbilledPayments = (priorSurplus + windowPayments - closedBillTotal).coerceAtLeast(0.0)

    val netByPool = (grossUnbilled - unbilledPayments).coerceAtLeast(0.0)
    val closedRemainingDue = closedCycles.sumOf { it.remainingDue.coerceAtLeast(0.0) }
    val debtAvailableForUnbilled = (totalCardDebt - closedRemainingDue).coerceAtLeast(0.0)

    val result = minOf(netByPool, debtAvailableForUnbilled).coerceAtLeast(0.0)
    return if (result <= 0.0001) 0.0 else result
}

private data class RawCycleWindow(
    val index: Int,
    val id: String,
    val label: String,
    val dateRange: String,
    val startMillis: Long,
    val endMillis: Long,
    val dueDate: String,
    val dueEndMillis: Long,
    val spend: Double
)

fun computeCreditCardBillingCycles(
    account: AccountEntity,
    accountTxs: List<TransactionEntity>,
    nowMillis: Long = System.currentTimeMillis(),
    cycleCount: Int = 4
): List<BillingCycleOption> {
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

    val charges = accountTxs.filter { tx ->
        tx.amount.isFinite() &&
            tx.amount > 0.0 &&
            (tx.type == TransactionType.EXPENSE || (tx.type == TransactionType.TRANSFER && tx.accountId == account.id))
    }
    val payments = accountTxs.filter { tx ->
        tx.amount.isFinite() &&
            tx.amount > 0.0 &&
            ((tx.type == TransactionType.CC_PAYMENT && tx.toAccountId == account.id) ||
                (tx.type == TransactionType.TRANSFER && tx.toAccountId == account.id) ||
                (tx.type == TransactionType.INCOME && tx.accountId == account.id))
    }

    val monthFormat = SimpleDateFormat("MMM yyyy", Locale.US)
    val dayFormat = SimpleDateFormat("d MMM", Locale.US)
    val fullDateFormat = SimpleDateFormat("d MMM yyyy", Locale.US)

    val rawCycles = (0 until count).map { i ->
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

        val spend = charges
            .filter { tx -> tx.timestamp in startMillis..endMillis }
            .sumOf { it.amount }
            .let { if (it.isFinite() && it > 0.0) it else 0.0 }

        RawCycleWindow(
            index = i,
            id = "cycle_$i",
            label = monthFormat.format(endCal.time),
            dateRange = "${dayFormat.format(startCal.time)} - ${dayFormat.format(endCal.time)}",
            startMillis = startMillis,
            endMillis = endMillis,
            dueDate = dueDateStr,
            dueEndMillis = dueEndMillis,
            spend = spend
        )
    }

    val safeBalance = if (account.balance.isFinite()) account.balance else 0.0
    val totalCardDebt = if (safeBalance < 0.0) abs(safeBalance) else 0.0

    val unbilledCharges = charges
        .filter { it.timestamp > latestClosedEndMillis }
        .sumOf { it.amount }
        .let { if (it.isFinite() && it > 0.0) it else 0.0 }

    // Cap each cycle's maximum possible unpaid debt by allocating current card debt from newest charges backward
    // so post-closing/unbilled current-cycle spending never inflates past closed statements as overdue.
    var debtRemainingToAssign = (totalCardDebt - unbilledCharges).coerceAtLeast(0.0)
    val debtCapByIndex = DoubleArray(rawCycles.size)
    for (i in rawCycles.indices) {
        val cap = minOf(rawCycles[i].spend, debtRemainingToAssign)
        debtCapByIndex[i] = cap
        debtRemainingToAssign = (debtRemainingToAssign - cap).coerceAtLeast(0.0)
    }

    // Reconcile payments chronologically (FIFO from oldest closed cycle to newest)
    val oldestStartMillis = rawCycles.lastOrNull()?.startMillis ?: 0L
    val priorCharges = charges.filter { it.timestamp < oldestStartMillis }.sumOf { it.amount }
    val priorPayments = payments.filter { it.timestamp < oldestStartMillis }.sumOf { it.amount }
    val priorSurplus = (priorPayments - priorCharges).coerceAtLeast(0.0)
    val windowPayments = payments.filter { it.timestamp >= oldestStartMillis }.sumOf { it.amount }
    var paymentPool = (priorSurplus + windowPayments).let { if (it.isFinite() && it > 0.0) it else 0.0 }

    val resolvedByIndex = arrayOfNulls<BillingCycleOption>(rawCycles.size)
    for (i in rawCycles.indices.reversed()) {
        val raw = rawCycles[i]
        val billAmount = raw.spend
        val fifoApplied = minOf(billAmount, paymentPool)
        paymentPool = (paymentPool - fifoApplied).coerceAtLeast(0.0)
        val fifoRemaining = (billAmount - fifoApplied).coerceAtLeast(0.0)

        val remainingDue = minOf(fifoRemaining, debtCapByIndex[i]).coerceIn(0.0, billAmount)
        val paidAmount = (billAmount - remainingDue).coerceIn(0.0, billAmount)
        val isClosed = nowMillis > raw.endMillis
        val isPaid = billAmount <= CREDIT_CARD_DUE_THRESHOLD || remainingDue <= CREDIT_CARD_DUE_THRESHOLD
        val isOverdue = isClosed && !isPaid && remainingDue > CREDIT_CARD_DUE_THRESHOLD && nowMillis > raw.dueEndMillis

        resolvedByIndex[i] = BillingCycleOption(
            id = raw.id,
            label = raw.label,
            dateRange = raw.dateRange,
            billAmount = billAmount,
            remainingDue = remainingDue,
            paidAmount = paidAmount,
            isPaid = isPaid,
            isOverdue = isOverdue,
            dueDate = raw.dueDate,
            dueEndMillis = raw.dueEndMillis,
            cycleSpend = billAmount,
            minPayment = 0.0,
            apr = "—"
        )
    }

    return resolvedByIndex.filterNotNull()
}
