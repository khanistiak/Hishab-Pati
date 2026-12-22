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
import androidx.compose.material3.HorizontalDivider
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
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalPrimaryCtaGradient
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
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
    goalsSavedTotal: Double = 0.0,
    goalsCount: Int = 0,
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
    // Keep Savings instruments strictly separate from Savings Goals
    val overallTotal = sanchoypotroTotal + fdrTotal + dpsTotal

    val sanchoypotroCount = sanchoypotroAccounts.size
    val fdrCount = fdrAccounts.size + fdrInstruments.size
    val dpsCount = dpsAccounts.size + dpsInstruments.size

    val cardBg = if (isDark) {
        Brush.linearGradient(
            listOf(
                primary.copy(alpha = 0.20f),
                secondary.copy(alpha = 0.14f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                primary.copy(alpha = 0.08f),
                secondary.copy(alpha = 0.06f)
            )
        )
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(BentoCardDefaults.CornerRadius),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = primary.copy(alpha = if (isDark) 0.30f else 0.18f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("plan_total_savings_button")
    ) {
        Column(
            modifier = Modifier
                .background(cardBg)
                .padding(16.dp)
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
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ctaGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Savings,
                            contentDescription = AppStrings.t("savings_category_title", language),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        val title = AppStrings.t("savings_category_title", language)
                        val subtitle = AppStrings.t("savings_details_subtitle", language)
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = bilingualFontFamily(title, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = bilingualFontFamily(subtitle, OutfitFontFamily),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                                fontSize = 11.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val totalText = CurrencyFormatter.format(overallTotal, currencySymbol, language = language)
            Text(
                text = totalText,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = bilingualFontFamily(totalText, OutfitFontFamily),
                    fontWeight = FontWeight.ExtraBold,
                    color = incomeTint,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("plan_total_savings_amount")
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SavingsMiniStatColumn(
                    label = if (isBn) "ডিপিএস (${CurrencyFormatter.formatNumber(dpsCount, language)})" else "DPS ($dpsCount)",
                    amount = CurrencyFormatter.format(dpsTotal, currencySymbol, language = language),
                    modifier = Modifier.weight(1f)
                )
                SavingsMiniStatColumn(
                    label = if (isBn) "এফডিআর (${CurrencyFormatter.formatNumber(fdrCount, language)})" else "FDR ($fdrCount)",
                    amount = CurrencyFormatter.format(fdrTotal, currencySymbol, language = language),
                    modifier = Modifier.weight(1f)
                )
                SavingsMiniStatColumn(
                    label = if (isBn) "সঞ্চয়পত্র (${CurrencyFormatter.formatNumber(sanchoypotroCount, language)})" else "Sanchoypotro ($sanchoypotroCount)",
                    amount = CurrencyFormatter.format(sanchoypotroTotal, currencySymbol, language = language),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SavingsMiniStatColumn(
    label: String,
    amount: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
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
                fontFamily = bilingualFontFamily(amount, OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Clean Savings / DPS / FDR card design showing essential instrument details without nested boxes.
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
            append(" · ")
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
        Column(modifier = Modifier.padding(16.dp)) {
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
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = if (isDark) 0.20f else 0.12f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = providerIcon,
                                contentDescription = providerLabel,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = bilingualFontFamily(displayTitle, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = providerLabel,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = bilingualFontFamily(providerLabel, OutfitFontFamily),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                                fontSize = 12.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                val typeLabel = item.instrumentType.getDisplayName(language)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = if (isDark) 0.20f else 0.12f)
                ) {
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(typeLabel, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            fontSize = 11.sp
                        ),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                val depositedText = CurrencyFormatter.format(item.depositedAmount, currencySymbol, language = language)
                Text(
                    text = depositedText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = bilingualFontFamily(depositedText, OutfitFontFamily),
                        fontWeight = FontWeight.ExtraBold,
                        color = incomeColor,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                val pctText = CurrencyFormatter.formatPercent(pct, language)
                Text(
                    text = pctText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = bilingualFontFamily(pctText, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        fontFeatureSettings = "tnum"
                    )
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (pct >= 100) incomeColor else accent,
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
                if (item.instrumentType == SavingsInstrumentType.DPS) {
                    CompactSavingsMetric(
                        label = AppStrings.t("dps_amount_label", language),
                        value = CurrencyFormatter.format(item.installmentAmount, currencySymbol, language = language),
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    CompactSavingsMetric(
                        label = AppStrings.t("maturity_value_label", language),
                        value = CurrencyFormatter.format(item.effectiveTotalAmount(), currencySymbol, language = language),
                        valueColor = incomeColor,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                CompactSavingsMetric(
                    label = AppStrings.t("maturity_date_label", language),
                    value = maturityDisplay,
                    alignEnd = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CompactSavingsMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = bilingualFontFamily(value, OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                color = valueColor,
                fontSize = 13.sp,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
