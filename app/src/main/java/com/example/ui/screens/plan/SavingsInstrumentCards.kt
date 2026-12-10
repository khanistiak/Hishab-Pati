package com.example.ui.screens.plan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.SavingsAccountKind
import com.example.data.local.entity.savingsKind
import com.example.data.model.AppLanguage
import com.example.data.model.SavingsInstrument
import com.example.data.model.SavingsInstrumentType
import com.example.data.model.SavingsProviderType
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.TranslucentCard
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalPrimaryCtaGradient
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun parseSavingsHexColor(hex: String, fallback: Color): Color {
    if (hex.isBlank()) return fallback
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

internal fun resolveSavingsMaturityDisplay(
    item: SavingsInstrument,
    language: AppLanguage
): String {
    val raw = when {
        item.maturityDateStr.isNotBlank() -> item.maturityDateStr.trim()
        item.maturityDateMillis != null ->
            SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(item.maturityDateMillis))
        else -> ""
    }
    if (raw.isBlank()) {
        return if (language == AppLanguage.BANGLA) "নির্ধারিত নয়" else "Not set"
    }
    return DateFormatter.localizeText(raw, language)
}

@Composable
fun PlanTotalSavingsCard(
    savingsAccounts: List<AccountEntity>,
    instruments: List<SavingsInstrument>,
    goalsSavedTotal: Double,
    goalsCount: Int,
    currencySymbol: String,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    val isBn = language == AppLanguage.BANGLA
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val ctaGradient = LocalPrimaryCtaGradient.current
    val incomeTint = semanticIncomeColor(isDark)

    val sanchoypotroAccounts = remember(savingsAccounts) {
        savingsAccounts.filter { it.savingsKind() == SavingsAccountKind.SANCHOYPOTRO }
    }
    val fdrAccounts = remember(savingsAccounts) {
        savingsAccounts.filter { it.savingsKind() == SavingsAccountKind.FDR }
    }
    val dpsAccounts = remember(savingsAccounts) {
        savingsAccounts.filter { it.savingsKind() == SavingsAccountKind.DPS }
    }
    val fdrInstruments = remember(instruments) {
        instruments.filter { it.instrumentType == SavingsInstrumentType.FDR }
    }
    val dpsInstruments = remember(instruments) {
        instruments.filter { it.instrumentType == SavingsInstrumentType.DPS }
    }

    val sanchoypotroTotal = remember(sanchoypotroAccounts) {
        sanchoypotroAccounts.sumOf { it.balance.coerceAtLeast(0.0) }
    }
    val fdrTotal = remember(fdrAccounts, fdrInstruments) {
        fdrAccounts.sumOf { it.balance.coerceAtLeast(0.0) } +
            fdrInstruments.sumOf { it.depositedAmount.coerceAtLeast(0.0) }
    }
    val dpsTotal = remember(dpsAccounts, dpsInstruments) {
        dpsAccounts.sumOf { it.balance.coerceAtLeast(0.0) } +
            dpsInstruments.sumOf { it.depositedAmount.coerceAtLeast(0.0) }
    }
    val overallTotal = sanchoypotroTotal + fdrTotal + dpsTotal + goalsSavedTotal.coerceAtLeast(0.0)

    val sanchoypotroCount = sanchoypotroAccounts.size
    val fdrCount = fdrAccounts.size + fdrInstruments.size
    val dpsCount = dpsAccounts.size + dpsInstruments.size

    val cardBg = if (isDark) {
        Brush.linearGradient(
            listOf(
                primary.copy(alpha = 0.24f),
                secondary.copy(alpha = 0.16f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                primary.copy(alpha = 0.10f),
                secondary.copy(alpha = 0.08f)
            )
        )
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(BentoCardDefaults.CornerRadius),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = primary.copy(alpha = if (isDark) 0.34f else 0.22f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("plan_total_savings_button")
    ) {
        Column(
            modifier = Modifier
                .background(cardBg)
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ctaGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Savings,
                            contentDescription = AppStrings.t("savings_category_title", language),
                            tint = Color.White,
                            modifier = Modifier.size(23.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppStrings.t("savings_category_title", language),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = AppStrings.t("savings_details_subtitle", language),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                fontSize = 12.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = primary.copy(alpha = if (isDark) 0.24f else 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = AppStrings.t("savings_details_title", language),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = primary
                            )
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = CurrencyFormatter.format(overallTotal, currencySymbol, language = language),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = incomeTint,
                    fontSize = 26.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("plan_total_savings_amount")
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SavingsMiniStatPill(
                    label = if (isBn) "সঞ্চয়পত্র (${CurrencyFormatter.formatNumber(sanchoypotroCount, language)})" else "Sanchoypotro ($sanchoypotroCount)",
                    amount = CurrencyFormatter.format(sanchoypotroTotal, currencySymbol, language = language),
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                SavingsMiniStatPill(
                    label = if (isBn) "এফডিআর (${CurrencyFormatter.formatNumber(fdrCount, language)})" else "FDR ($fdrCount)",
                    amount = CurrencyFormatter.format(fdrTotal, currencySymbol, language = language),
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                SavingsMiniStatPill(
                    label = if (isBn) "ডিপিএস (${CurrencyFormatter.formatNumber(dpsCount, language)})" else "DPS ($dpsCount)",
                    amount = CurrencyFormatter.format(dpsTotal, currencySymbol, language = language),
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }

            if (goalsCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBn) "সঞ্চয় লক্ষ্য (${CurrencyFormatter.formatNumber(goalsCount, language)})" else "Savings Goals ($goalsCount)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Text(
                        text = CurrencyFormatter.format(goalsSavedTotal, currencySymbol, language = language),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SavingsMiniStatPill(
    label: String,
    amount: String,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isDark) {
            Color.White.copy(alpha = 0.06f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.45f)
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 12.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Custom Savings / DPS / FDR card design tailored separately from Debit/Credit/MFS/Cash cards.
 */
@Composable
fun SavingsInstrumentCard(
    item: SavingsInstrument,
    currencySymbol: String,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    val isBn = language == AppLanguage.BANGLA
    val accent = parseSavingsHexColor(item.resolvedColorHex(), MaterialTheme.colorScheme.primary)
    val incomeColor = semanticIncomeColor(isDark)
    val progress = item.progressFraction()
    val pct = (progress * 100f).toInt().coerceIn(0, 100)
    val maturityDisplay = remember(item.maturityDateMillis, item.maturityDateStr, language) {
        resolveSavingsMaturityDisplay(item, language)
    }

    val providerIcon = if (item.providerType == SavingsProviderType.MFS) {
        Icons.Default.Smartphone
    } else {
        Icons.Default.AccountBalance
    }
    val providerLabel = buildString {
        append(item.providerType.getDisplayName(language))
        if (item.providerName.isNotBlank()) {
            append(" • ")
            append(item.providerName)
        }
    }
    val displayTitle = item.title.ifBlank {
        if (item.providerName.isNotBlank()) {
            "${item.providerName} ${item.instrumentType.getDisplayName(language)}"
        } else {
            item.instrumentType.getDisplayName(language)
        }
    }

    TranslucentCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("savings_instrument_card_${item.id}"),
        onClick = onClick,
        cornerRadius = BentoCardDefaults.CornerRadius,
        isDarkTheme = isDark
    ) {
        Column {
            // Top colored signature ribbon (distinct Savings certificate card visual)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent, accent.copy(alpha = 0.5f))
                        )
                    )
            )

            Column(modifier = Modifier.padding(16.dp)) {
                // Header row: Provider icon + Title/Provider + Type Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = accent.copy(alpha = if (isDark) 0.22f else 0.12f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = providerIcon,
                                    contentDescription = providerLabel,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = displayTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (item.accountNumberLast4.isNotBlank()) {
                                    Text(
                                        text = "••${CurrencyFormatter.localizeDigits(item.accountNumberLast4, language)}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = providerLabel,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                    fontSize = 12.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = if (isDark) 0.24f else 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f))
                    ) {
                        Text(
                            text = item.instrumentType.getDisplayName(language),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = accent,
                                fontSize = 11.sp
                            ),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Progress bar + Deposited amount summary
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${AppStrings.t("deposited_so_far_label", language)}: ${
                            CurrencyFormatter.format(item.depositedAmount, currencySymbol, language = language)
                        }",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = incomeColor
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = CurrencyFormatter.formatPercent(pct, language),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = accent
                        )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (pct >= 100) IncomeGreen else accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                        alpha = if (isDark) 0.5f else 0.8f
                    ),
                    strokeCap = StrokeCap.Round
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 2x2 Metrics Grid: full DPS details or FDR details
                if (item.instrumentType == SavingsInstrumentType.DPS) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DpsMetricTile(
                            label = AppStrings.t("dps_amount_label", language),
                            value = CurrencyFormatter.format(
                                item.installmentAmount,
                                currencySymbol,
                                language = language
                            ),
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        DpsMetricTile(
                            label = AppStrings.t("maturity_date_label", language),
                            value = maturityDisplay,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DpsMetricTile(
                            label = AppStrings.t("total_amount_label", language),
                            value = CurrencyFormatter.format(
                                item.effectiveTotalAmount(),
                                currencySymbol,
                                language = language
                            ),
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        DpsMetricTile(
                            label = AppStrings.t("remaining_amount_label", language),
                            value = CurrencyFormatter.format(
                                item.remainingAmount(),
                                currencySymbol,
                                language = language
                            ),
                            valueColor = if (item.remainingAmount() <= 0.001) incomeColor else MaterialTheme.colorScheme.onSurface,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DpsMetricTile(
                            label = AppStrings.t("principal_amount_label", language),
                            value = CurrencyFormatter.format(
                                item.depositedAmount,
                                currencySymbol,
                                language = language
                            ),
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        DpsMetricTile(
                            label = AppStrings.t("maturity_date_label", language),
                            value = maturityDisplay,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DpsMetricTile(
                            label = AppStrings.t("maturity_value_label", language),
                            value = CurrencyFormatter.format(
                                item.effectiveTotalAmount(),
                                currencySymbol,
                                language = language
                            ),
                            valueColor = incomeColor,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        val rateText = if (item.interestRate > 0.0) {
                            "${CurrencyFormatter.localizeDigits(String.format(Locale.US, "%.2f", item.interestRate).trimEnd('0').trimEnd('.'), language)}%"
                        } else {
                            if (isBn) "নির্ধারিত নয়" else "—"
                        }
                        DpsMetricTile(
                            label = AppStrings.t("profit_rate_label", language),
                            value = rateText,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DpsMetricTile(
    label: String,
    value: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isDark) {
            Color.White.copy(alpha = 0.05f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        },
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = valueColor,
                    fontSize = 12.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
