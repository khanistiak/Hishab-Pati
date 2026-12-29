package com.example.ui.screens.plan

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AppLanguage
import com.example.ui.components.AppSpacing
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CategoryIcon
import com.example.ui.components.OdometerNumberText
import com.example.ui.components.TranslucentCard
import com.example.ui.components.rememberMotionEnabled
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppHaptics
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.IncomeStreamItem
import com.example.ui.util.IncomeTrackerSummary
import com.example.ui.util.LocalHapticsEnabled
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

private class IncomeHeroWaveRenderCache(
    private val isDark: Boolean,
    private val incomeAccent: Color,
    private val secondaryWave: Color,
    private val tertiaryWave: Color
) {
    val fillPaths = Array(3) { Path() }
    val crestPaths = Array(3) { Path() }
    val brushes = arrayOfNulls<Brush>(3)
    private var cachedHeightPx = -1f

    private val rimTint: Color = if (isDark) {
        lerp(tertiaryWave, Color.White, 0.35f)
    } else {
        lerp(Color.White, tertiaryWave, 0.25f)
    }

    val rimColors: Array<Color?> = arrayOf(
        null,
        rimTint.copy(alpha = if (isDark) 0.22f else 0.48f),
        rimTint.copy(alpha = if (isDark) 0.28f else 0.60f)
    )

    fun ensureBrushes(h: Float) {
        if (cachedHeightPx == h) return
        cachedHeightPx = h
        brushes[0] = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                tertiaryWave.copy(alpha = if (isDark) 0.13f else 0.14f),
                secondaryWave.copy(alpha = 0.08f)
            ),
            startY = h * 0.50f,
            endY = h
        )
        brushes[1] = Brush.verticalGradient(
            colors = listOf(
                secondaryWave.copy(alpha = if (isDark) 0.19f else 0.18f),
                incomeAccent.copy(alpha = 0.09f)
            ),
            startY = h * 0.62f,
            endY = h
        )
        brushes[2] = Brush.verticalGradient(
            colors = listOf(
                incomeAccent.copy(alpha = if (isDark) 0.27f else 0.25f),
                incomeAccent.copy(alpha = if (isDark) 0.15f else 0.13f)
            ),
            startY = h * 0.73f,
            endY = h
        )
    }
}

@Composable
internal fun IncomeTotalHeroCard(
    summary: IncomeTrackerSummary,
    periodBadgeLabel: String,
    currencySymbol: String,
    language: AppLanguage,
    hideBalance: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BANGLA
    val cardShape = remember { RoundedCornerShape(BentoCardDefaults.CornerRadius) }
    val surfaceColor = remember(isDark) { BentoCardDefaults.containerColor(isDark) }
    val borderStroke = remember(isDark) { BentoCardDefaults.borderStroke(isDark, width = 0.9.dp) }
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.28f) else Color(0xFF0F172A).copy(alpha = 0.065f)

    val incomeAccent = semanticIncomeColor(isDark)
    val secondaryWave = if (isDark) Color(0xFF2DD4BF) else Color(0xFF14B8A6)
    val tertiaryWave = if (isDark) Color(0xFF6EE7B7) else Color(0xFF34D399)
    val expenseAccent = semanticExpenseColor(isDark)
    val motionEnabled = rememberMotionEnabled()
    val reducedMotion = rememberReducedMotionEnabled()
    val isInInspectionMode = LocalInspectionMode.current
    val shouldAnimateWave = !isInInspectionMode && !reducedMotion
    val density = LocalDensity.current
    val twoPi = (2.0 * Math.PI).toFloat()

    // Slow, calm, out-of-phase emerald ambient swells (strictly integer multipliers -> zero loop snap)
    val phase0State: androidx.compose.runtime.State<Float>?
    val phase1State: androidx.compose.runtime.State<Float>?
    val phase2State: androidx.compose.runtime.State<Float>?
    if (shouldAnimateWave) {
        val infiniteTransition = rememberInfiniteTransition(label = "income_hero_waves")
        phase0State = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = twoPi,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 15600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "income_wave_phase_0"
        )
        phase1State = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = twoPi,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "income_wave_phase_1"
        )
        phase2State = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = twoPi,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 11200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "income_wave_phase_2"
        )
    } else {
        phase0State = null
        phase1State = null
        phase2State = null
    }

    val waveCache = remember(isDark, incomeAccent, secondaryWave, tertiaryWave) {
        IncomeHeroWaveRenderCache(
            isDark = isDark,
            incomeAccent = incomeAccent,
            secondaryWave = secondaryWave,
            tertiaryWave = tertiaryWave
        )
    }
    val rimStroke = remember(density) {
        Stroke(
            width = with(density) { 1.0.dp.toPx() },
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    }

    val maskedAmount = remember(currencySymbol) { "$currencySymbol••••••" }
    val totalStr = remember(summary.totalIncome, currencySymbol, language, hideBalance, maskedAmount) {
        if (hideBalance) maskedAmount else CurrencyFormatter.format(summary.totalIncome, currencySymbol, language = language)
    }
    val avgStr = remember(summary.avgMonthly, currencySymbol, language, hideBalance, maskedAmount) {
        if (hideBalance) maskedAmount else CurrencyFormatter.format(summary.avgMonthly, currencySymbol, language = language)
    }

    val totalLabel = AppStrings.t("total_income", language).let { if (isBn) it else it.uppercase(Locale.US) }
    val avgLabel = AppStrings.t("avg_monthly", language)
    val vsPrevLabel = if (isBn) "পূর্বের তুলনায়" else "vs prev"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDark) 3.dp else 5.dp,
                shape = cardShape,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(cardShape)
            .background(surfaceColor)
            .border(borderStroke, cardShape)
            .testTag("income_total_hero_card")
    ) {
        // Subtle top HDR rim highlight matching Liquid Glass Bento cards
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .background(
                    Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(Color.White.copy(alpha = 0.06f), Color.Transparent)
                        } else {
                            listOf(Color.White.copy(alpha = 0.85f), Color.Transparent)
                        }
                    )
                )
        )

        // Proportional 3-layer emerald/mint ambient wave (~36%–46% of card height, behind footer row)
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { clip = false }
        ) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            waveCache.ensureBrushes(h)

            val p0 = phase0State?.value ?: 0f
            val p1 = phase1State?.value ?: 0f
            val p2 = phase2State?.value ?: 0f
            val segments = 20
            val dx = w / segments
            val handleDx = dx / 3f
            val tanScale = 1f / (3f * segments)

            fun drawSmoothWave(
                layerIndex: Int,
                baseYFraction: Float,
                primaryAmpFraction: Float,
                primaryFreq: Float,
                primaryPhaseOffset: Float,
                secondaryAmpFraction: Float,
                secondaryFreq: Float,
                secondaryPhaseOffset: Float,
                breathOffset: Float
            ) {
                val fillBrush = waveCache.brushes[layerIndex] ?: return
                val rimColor = waveCache.rimColors[layerIndex]
                val fillPath = waveCache.fillPaths[layerIndex]
                val crestPath = waveCache.crestPaths[layerIndex]
                fillPath.rewind()
                if (rimColor != null) crestPath.rewind()

                val baseY = h * (baseYFraction + breathOffset)
                val amp1 = h * primaryAmpFraction
                val amp2 = h * secondaryAmpFraction
                val k1 = twoPi * primaryFreq
                val k2 = twoPi * secondaryFreq

                var prevX = 0f
                var prevY = baseY +
                    kotlin.math.sin(primaryPhaseOffset) * amp1 +
                    kotlin.math.sin(secondaryPhaseOffset) * amp2
                var prevM = (
                    kotlin.math.cos(primaryPhaseOffset) * amp1 * k1 +
                        kotlin.math.cos(secondaryPhaseOffset) * amp2 * k2
                    ) * tanScale

                fillPath.moveTo(prevX, prevY)
                if (rimColor != null) crestPath.moveTo(prevX, prevY)

                for (i in 1..segments) {
                    val t = i.toFloat() / segments
                    val x = i * dx
                    val a1 = t * k1 + primaryPhaseOffset
                    val a2 = t * k2 + secondaryPhaseOffset
                    val y = baseY +
                        kotlin.math.sin(a1) * amp1 +
                        kotlin.math.sin(a2) * amp2
                    val m = (
                        kotlin.math.cos(a1) * amp1 * k1 +
                            kotlin.math.cos(a2) * amp2 * k2
                        ) * tanScale

                    val c1x = prevX + handleDx
                    val c1y = prevY + prevM
                    val c2x = x - handleDx
                    val c2y = y - m

                    fillPath.cubicTo(c1x, c1y, c2x, c2y, x, y)
                    if (rimColor != null) crestPath.cubicTo(c1x, c1y, c2x, c2y, x, y)

                    prevX = x
                    prevY = y
                    prevM = m
                }
                fillPath.lineTo(w, h)
                fillPath.lineTo(0f, h)
                fillPath.close()

                drawPath(path = fillPath, brush = fillBrush)
                if (rimColor != null) {
                    drawPath(path = crestPath, color = rimColor, style = rimStroke)
                }
            }

            // Gentle vertical breathing using unit integer multipliers
            val b0 = if (phase0State != null) kotlin.math.sin(p0) * 0.012f else 0f
            val b1 = if (phase1State != null) kotlin.math.cos(p1) * 0.011f else 0f
            val b2 = if (phase2State != null) kotlin.math.sin(p2 + 0.9f) * 0.009f else 0f

            // Layer 1: Far soft mint veil (~36–45.5% from bottom, stays well below hero amount)
            drawSmoothWave(
                layerIndex = 0,
                baseYFraction = 0.62f,
                primaryAmpFraction = 0.050f,
                primaryFreq = 0.90f,
                primaryPhaseOffset = -p0 + 0.35f,
                secondaryAmpFraction = 0.013f,
                secondaryFreq = 1.80f,
                secondaryPhaseOffset = p1 + 1.4f,
                breathOffset = b0
            )

            // Layer 2: Mid teal-emerald swell sweeping gently behind footer row
            drawSmoothWave(
                layerIndex = 1,
                baseYFraction = 0.70f,
                primaryAmpFraction = 0.048f,
                primaryFreq = 1.12f,
                primaryPhaseOffset = p1 + 2.0f,
                secondaryAmpFraction = 0.013f,
                secondaryFreq = 2.25f,
                secondaryPhaseOffset = -p0 + 0.7f,
                breathOffset = b1
            )

            // Layer 3: Front glassy emerald foreground wave with crisp rim highlight
            drawSmoothWave(
                layerIndex = 2,
                baseYFraction = 0.80f,
                primaryAmpFraction = 0.038f,
                primaryFreq = 0.98f,
                primaryPhaseOffset = -p2 + 3.2f,
                secondaryAmpFraction = 0.010f,
                secondaryFreq = 1.96f,
                secondaryPhaseOffset = p0 + 2.1f,
                breathOffset = b2
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = AppSpacing.cardPaddingHorizontal,
                    end = AppSpacing.cardPaddingHorizontal,
                    top = AppSpacing.cardPaddingVertical,
                    bottom = 18.dp
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = totalLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = bilingualFontFamily(totalLabel, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            letterSpacing = if (isBn) 0.sp else 0.8.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = incomeAccent.copy(alpha = if (isDark) 0.18f else 0.11f)
                    ) {
                        Text(
                            text = periodBadgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(periodBadgeLabel, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp,
                                color = incomeAccent,
                                fontFeatureSettings = "tnum"
                            ),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                }

                // Compact top-right emerald circular indicator ring
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(incomeAccent.copy(alpha = if (isDark) 0.14f else 0.09f))
                        .border(
                            width = 1.dp,
                            color = incomeAccent.copy(alpha = if (isDark) 0.40f else 0.28f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = null,
                        tint = incomeAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            OdometerNumberText(
                text = totalStr,
                numericValue = if (hideBalance) null else summary.totalIncome,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = bilingualFontFamily(totalStr, OutfitFontFamily),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 30.sp,
                    letterSpacing = (-0.6).sp,
                    color = incomeAccent,
                    fontFeatureSettings = "tnum"
                ),
                minFontSize = 20.sp,
                motionEnabled = motionEnabled,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = avgLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(avgLabel, OutfitFontFamily),
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
                        ),
                        maxLines = 1
                    )
                    OdometerNumberText(
                        text = avgStr,
                        numericValue = if (hideBalance) null else summary.avgMonthly,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = bilingualFontFamily(avgStr, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFeatureSettings = "tnum"
                        ),
                        minFontSize = 13.sp,
                        motionEnabled = motionEnabled
                    )
                }

                // Delta pill badge + subtle comparison label
                val delta = summary.deltaPct
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (delta != null) {
                        val isPositive = delta >= 0.0
                        val badgeColor = if (isPositive) incomeAccent else expenseAccent
                        val pctRaw = String.format(Locale.US, "%.1f", abs(delta))
                        val pctStr = if (isBn) CurrencyFormatter.convertToBanglaDigits(pctRaw) else pctRaw
                        val deltaText = if (isPositive) "▲ $pctStr%" else "▼ $pctStr%"
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = badgeColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                            border = BorderStroke(0.75.dp, badgeColor.copy(alpha = if (isDark) 0.38f else 0.30f))
                        ) {
                            Text(
                                text = deltaText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = bilingualFontFamily(deltaText, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = badgeColor,
                                    fontFeatureSettings = "tnum"
                                ),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp),
                                maxLines = 1
                            )
                        }
                    } else {
                        val zeroText = if (isBn) "০.০%" else "0.0%"
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Text(
                                text = zeroText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = bilingualFontFamily(zeroText, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                    fontFeatureSettings = "tnum"
                                ),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp),
                                maxLines = 1
                            )
                        }
                    }

                    Text(
                        text = vsPrevLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(vsPrevLabel, OutfitFontFamily),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.48f)
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
internal fun IncomeTrendCard(
    summary: IncomeTrackerSummary,
    currencySymbol: String,
    language: AppLanguage,
    hideBalance: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BANGLA
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val density = LocalDensity.current
    val incomeAccent = semanticIncomeColor(isDark)
    val expenseAccent = semanticExpenseColor(isDark)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.42f)
    val dotHaloColor = remember(isDark) { BentoCardDefaults.containerColor(isDark) }
    val maskedShort = remember(currencySymbol) { "$currencySymbol••••" }
    val maskedFull = remember(currencySymbol) { "$currencySymbol••••••" }

    val peakAmount = summary.peakAmount
    val peakIndex = remember(summary.trendAmounts, peakAmount) {
        if (peakAmount > 0.0) summary.trendAmounts.indexOfFirst { it == peakAmount }.coerceAtLeast(0) else -1
    }
    val avgRatio = remember(summary.avgMonthly, peakAmount) {
        if (peakAmount > 0.0) (summary.avgMonthly / peakAmount).toFloat().coerceIn(0f, 1f) else 0f
    }

    var selectedIndex by remember(summary.trendMonths, summary.trendAmounts) {
        mutableStateOf<Int?>(null)
    }

    TranslucentCard(
        isDarkTheme = isDark,
        modifier = modifier
            .fillMaxWidth()
            .testTag("income_trend_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppSpacing.cardPaddingHorizontal,
                    vertical = AppSpacing.cardPaddingVertical
                )
        ) {
            if (summary.hasTrendData && summary.trendPoints.isNotEmpty()) {
                // Equal, compact, balanced 3-column period metadata strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val peakText = if (hideBalance) maskedShort else CurrencyFormatter.formatCompact(peakAmount, currencySymbol, language = language)
                    val peakChipLabel = if (summary.peakLabel.isNotBlank()) {
                        "${if (isBn) "সর্বোচ্চ" else "Peak"} · ${summary.peakLabel}"
                    } else {
                        if (isBn) "সর্বোচ্চ" else "Peak"
                    }
                    TrendStatChip(
                        label = peakChipLabel,
                        value = peakText,
                        accent = incomeAccent,
                        isDark = isDark,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    val activeStr = if (isBn) {
                        "${CurrencyFormatter.convertToBanglaDigits(summary.activeMonthsCount.toString())}/${CurrencyFormatter.convertToBanglaDigits(summary.monthsCount.toString())}"
                    } else {
                        "${summary.activeMonthsCount}/${summary.monthsCount}"
                    }
                    TrendStatChip(
                        label = if (isBn) "সক্রিয় মাস" else "Active",
                        value = activeStr,
                        accent = MaterialTheme.colorScheme.primary,
                        isDark = isDark,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    val entriesStr = if (isBn) {
                        CurrencyFormatter.convertToBanglaDigits(summary.totalTransactionsCount.toString())
                    } else {
                        summary.totalTransactionsCount.toString()
                    }
                    TrendStatChip(
                        label = if (isBn) "এন্ট্রি" else "Entries",
                        value = entriesStr,
                        accent = MaterialTheme.colorScheme.secondary,
                        isDark = isDark,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Interactive tooltip pill / subtle inspection hint (fixed min height prevents vertical jump)
                val activeIdx = selectedIndex?.takeIf { it in summary.trendPoints.indices }
                AnimatedContent(
                    targetState = activeIdx,
                    transitionSpec = {
                        fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                    },
                    label = "income_trend_tooltip",
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                ) { idx ->
                    if (idx == null) {
                        val hintText = if (isBn) {
                            "মাসিক তথ্য দেখতে চার্টে ট্যাপ বা ড্র্যাগ করুন"
                        } else {
                            "Tap or drag chart to inspect a month"
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 38.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = hintText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(hintText, OutfitFontFamily),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        val fullLabel = summary.trendFullLabels.getOrNull(idx)
                            ?: summary.trendMonths.getOrNull(idx).orEmpty()
                        val amountVal = summary.trendAmounts.getOrNull(idx) ?: 0.0
                        val entryCount = summary.trendCounts.getOrNull(idx) ?: 0
                        val prevVal = if (idx > 0) summary.trendAmounts.getOrNull(idx - 1) else null
                        val momDelta = when {
                            prevVal != null && prevVal > 0.0 -> ((amountVal - prevVal) / prevVal) * 100.0
                            prevVal != null && amountVal > 0.0 -> 100.0
                            else -> null
                        }
                        val amountStr = if (hideBalance) maskedFull else CurrencyFormatter.format(amountVal, currencySymbol, language = language)
                        val countNum = if (isBn) CurrencyFormatter.convertToBanglaDigits(entryCount.toString()) else entryCount.toString()
                        val entryLabel = if (isBn) {
                            "$countNum টি এন্ট্রি"
                        } else {
                            "$countNum ${if (entryCount == 1) "entry" else "entries"}"
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = incomeAccent.copy(alpha = if (isDark) 0.14f else 0.09f),
                            border = BorderStroke(0.75.dp, incomeAccent.copy(alpha = if (isDark) 0.34f else 0.24f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedIndex = null }
                                .testTag("income_trend_tooltip_pill")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = fullLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = bilingualFontFamily(fullLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "·",
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = entryLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(entryLabel, OutfitFontFamily),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (momDelta != null && !hideBalance) {
                                        val isUp = momDelta >= 0.0
                                        val deltaColor = if (isUp) incomeAccent else expenseAccent
                                        val pctRaw = String.format(Locale.US, "%.0f", abs(momDelta))
                                        val pctStr = if (isBn) CurrencyFormatter.convertToBanglaDigits(pctRaw) else pctRaw
                                        val dText = if (isUp) "▲$pctStr%" else "▼$pctStr%"
                                        Text(
                                            text = dText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(dText, OutfitFontFamily),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = deltaColor,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Text(
                                        text = amountStr,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = bilingualFontFamily(amountStr, OutfitFontFamily),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.5.sp,
                                            color = incomeAccent,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val months = summary.trendMonths
                val normalizedPoints = summary.trendPoints
                val padHorizontalPx = with(density) { 8.dp.toPx() }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .pointerInput(normalizedPoints.size) {
                            fun resolveNearestIndex(x: Float): Int {
                                if (normalizedPoints.size <= 1) return 0
                                val chartW = (size.width - padHorizontalPx * 2).coerceAtLeast(1f)
                                val frac = ((x - padHorizontalPx) / chartW).coerceIn(0f, 1f)
                                return (frac * (normalizedPoints.size - 1)).roundToInt()
                                    .coerceIn(0, normalizedPoints.lastIndex)
                            }
                            detectTapGestures { offset ->
                                val idx = resolveNearestIndex(offset.x)
                                AppHaptics.performTap(view, hapticsEnabled)
                                selectedIndex = if (selectedIndex == idx) null else idx
                            }
                        }
                        .pointerInput(normalizedPoints.size) {
                            fun resolveNearestIndex(x: Float): Int {
                                if (normalizedPoints.size <= 1) return 0
                                val chartW = (size.width - padHorizontalPx * 2).coerceAtLeast(1f)
                                val frac = ((x - padHorizontalPx) / chartW).coerceIn(0f, 1f)
                                return (frac * (normalizedPoints.size - 1)).roundToInt()
                                    .coerceIn(0, normalizedPoints.lastIndex)
                            }
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    val idx = resolveNearestIndex(offset.x)
                                    if (selectedIndex != idx) {
                                        AppHaptics.performTap(view, hapticsEnabled)
                                        selectedIndex = idx
                                    }
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val idx = resolveNearestIndex(change.position.x)
                                    if (selectedIndex != idx) {
                                        AppHaptics.performTap(view, hapticsEnabled)
                                        selectedIndex = idx
                                    }
                                }
                            )
                        }
                        .testTag("income_trend_chart_canvas")
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(128.dp)
                    ) {
                        val padTop = 10.dp.toPx()
                        val padBottom = 8.dp.toPx()
                        val padHorizontal = padHorizontalPx
                        val chartW = (size.width - padHorizontal * 2).coerceAtLeast(1f)
                        val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                        val bottomY = padTop + chartH

                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()), 0f)
                        val strokeThin = 0.75.dp.toPx()

                        // Subtle horizontal gridlines (0%, 50%, 100%)
                        listOf(0f, 0.5f, 1f).forEach { frac ->
                            val y = bottomY - (frac * chartH)
                            drawLine(
                                color = gridColor,
                                start = Offset(padHorizontal, y),
                                end = Offset(padHorizontal + chartW, y),
                                strokeWidth = strokeThin,
                                pathEffect = if (frac > 0f) dashEffect else null
                            )
                        }

                        // Subtle average reference line
                        if (avgRatio > 0.06f && avgRatio < 0.96f) {
                            val avgY = bottomY - (avgRatio * chartH)
                            drawLine(
                                color = incomeAccent.copy(alpha = if (isDark) 0.35f else 0.30f),
                                start = Offset(padHorizontal, avgY),
                                end = Offset(padHorizontal + chartW, avgY),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()), 0f)
                            )
                        }

                        val points = if (normalizedPoints.size == 1) {
                            val y = bottomY - (normalizedPoints.first().coerceIn(0f, 1f) * chartH)
                            listOf(Offset(padHorizontal + chartW * 0.5f, y))
                        } else {
                            val stepX = chartW / (normalizedPoints.size - 1)
                            normalizedPoints.mapIndexed { idx, normY ->
                                val x = padHorizontal + idx * stepX
                                val y = bottomY - (normY.coerceIn(0f, 1f) * chartH)
                                Offset(x, y)
                            }
                        }

                        if (points.size > 1) {
                            val linePath = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 0 until points.lastIndex) {
                                    val p0 = points[i]
                                    val p1 = points[i + 1]
                                    val midX = (p0.x + p1.x) * 0.5f
                                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                                }
                            }

                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(points.last().x, bottomY)
                                lineTo(points.first().x, bottomY)
                                close()
                            }

                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        incomeAccent.copy(alpha = if (isDark) 0.28f else 0.22f),
                                        incomeAccent.copy(alpha = if (isDark) 0.04f else 0.02f),
                                        Color.Transparent
                                    ),
                                    startY = padTop,
                                    endY = bottomY
                                )
                            )

                            drawPath(
                                path = linePath,
                                color = incomeAccent,
                                style = Stroke(
                                    width = 2.4.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }

                        // Vertical guide line for selected point
                        val selIdx = selectedIndex?.takeIf { it in points.indices }
                        if (selIdx != null) {
                            val selPt = points[selIdx]
                            drawLine(
                                color = incomeAccent.copy(alpha = if (isDark) 0.55f else 0.45f),
                                start = Offset(selPt.x, padTop),
                                end = Offset(selPt.x, bottomY),
                                strokeWidth = 1.25.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()), 0f)
                            )
                        }

                        // Markers with peak and selected emphasis rings
                        points.forEachIndexed { idx, pt ->
                            val isSelected = idx == selIdx
                            val isPeak = idx == peakIndex && points.size > 1
                            if (isSelected) {
                                drawCircle(
                                    color = incomeAccent.copy(alpha = if (isDark) 0.30f else 0.24f),
                                    radius = 10.dp.toPx(),
                                    center = pt
                                )
                            } else if (isPeak) {
                                drawCircle(
                                    color = incomeAccent.copy(alpha = if (isDark) 0.20f else 0.16f),
                                    radius = 8.dp.toPx(),
                                    center = pt
                                )
                            }
                            drawCircle(
                                color = dotHaloColor,
                                radius = (when {
                                    isSelected -> 5.8.dp
                                    isPeak -> 4.8.dp
                                    else -> 3.8.dp
                                }).toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = incomeAccent,
                                radius = (when {
                                    isSelected -> 4.dp
                                    isPeak -> 3.2.dp
                                    else -> 2.5.dp
                                }).toPx(),
                                center = pt
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Thinned interactive X-axis labels
                val displayedLabelEntries = remember(months) {
                    val all = months.mapIndexed { idx, m -> idx to m }
                    if (all.size <= 7) {
                        all
                    } else {
                        val step = (all.size / 6).coerceAtLeast(2)
                        all.filter { (index, _) ->
                            index == 0 || index == all.lastIndex || index % step == 0
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    displayedLabelEntries.forEach { (idx, m) ->
                        val isLabelSelected = idx == activeIdx
                        Text(
                            text = m,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(m, OutfitFontFamily),
                                fontSize = 10.5.sp,
                                fontWeight = if (isLabelSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isLabelSelected) incomeAccent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    AppHaptics.performTap(view, hapticsEnabled)
                                    selectedIndex = if (selectedIndex == idx) null else idx
                                }
                                .padding(horizontal = 3.dp, vertical = 2.dp)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val emptyTitle = if (isBn) "কোনো আয়ের তথ্য পাওয়া যায়নি" else "No income data for the selected period"
                    val emptyDesc = if (isBn) {
                        "আয় যুক্ত করলে এখানে মাসিক গতিপ্রকৃতি দেখা যাবে"
                    } else {
                        "Logged income will display monthly trajectories here."
                    }
                    Text(
                        text = emptyTitle,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = bilingualFontFamily(emptyTitle, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = emptyDesc,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = bilingualFontFamily(emptyDesc, OutfitFontFamily),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendStatChip(
    label: String,
    value: String,
    accent: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = if (isDark) 0.12f else 0.075f),
        border = BorderStroke(0.6.dp, accent.copy(alpha = if (isDark) 0.24f else 0.16f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.60f)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = bilingualFontFamily(value, OutfitFontFamily),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun IncomeStreamBentoCard(
    stream: IncomeStreamItem,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: AppLanguage,
    hideBalance: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BANGLA
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val incomeAccent = semanticIncomeColor(isDark)
    val (iconName, colorHex) = remember(stream.title, categories) {
        resolveIncomeStreamVisual(stream.title, categories)
    }

    val localizedBadge = when (stream.typeBadge) {
        "Monthly" -> if (isBn) "মাসিক" else "Monthly"
        "Regular" -> if (isBn) "নিয়মিত" else "Regular"
        "One-time" -> if (isBn) "এককালীন" else "One-time"
        else -> stream.typeBadge
    }

    val consistencyColor = when {
        stream.consistencyPct >= 65 -> incomeAccent
        stream.consistencyPct >= 35 -> if (isDark) Color(0xFF60A5FA) else Color(0xFF4F46E5)
        else -> if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    }

    val amountStr = remember(stream.totalAmount, currencySymbol, language, hideBalance) {
        if (hideBalance) "$currencySymbol••••••" else CurrencyFormatter.format(stream.totalAmount, currencySymbol, language = language)
    }
    val shareFormatted = remember(stream.sharePct, isBn) {
        String.format(Locale.US, "%.1f", stream.sharePct).let {
            if (isBn) CurrencyFormatter.convertToBanglaDigits(it) else it
        }
    }
    val consistencyFormatted = remember(stream.consistencyPct, isBn) {
        if (isBn) CurrencyFormatter.convertToBanglaDigits(stream.consistencyPct.toString()) else stream.consistencyPct.toString()
    }
    val shortLastDate = remember(stream.latestTimestamp, stream.lastReceivedDate) {
        if (stream.latestTimestamp > 0L) formatShortStreamDate(stream.latestTimestamp) else stream.lastReceivedDate
    }

    TranslucentCard(
        cornerRadius = BentoCardDefaults.CompactCornerRadius,
        elevation = 3.dp,
        isDarkTheme = isDark,
        onClick = {
            AppHaptics.performTap(view, hapticsEnabled)
            onClick()
        },
        modifier = modifier
            .fillMaxWidth()
            .testTag("income_stream_card_${stream.title.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top compact row: Icon + (Title + cadence chip) | Amount + chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryIcon(
                    iconName = iconName,
                    colorHex = colorHex,
                    size = 36.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = stream.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = bilingualFontFamily(stream.title, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.09f)
                        ) {
                            Text(
                                text = localizedBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(localizedBadge, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    color = if (isDark) MaterialTheme.colorScheme.primary.copy(alpha = 0.95f) else MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.padding(horizontal = 6.5.dp, vertical = 1.5.dp),
                                maxLines = 1
                            )
                        }

                        val countStr = if (isBn) {
                            CurrencyFormatter.convertToBanglaDigits(stream.paymentCount.toString())
                        } else {
                            stream.paymentCount.toString()
                        }
                        val countLabel = "$countStr ${AppStrings.t("payments_count", language)}"
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(countLabel, OutfitFontFamily),
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f),
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = amountStr,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = bilingualFontFamily(amountStr, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = incomeAccent,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.36f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(9.dp))

            // Single compact progress + metadata strip (no oversized gaps)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.72f))
            ) {
                val fraction = (stream.consistencyPct / 100f).coerceIn(0.03f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(consistencyColor)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val shareText = "${AppStrings.t("share", language)} $shareFormatted%"
                Text(
                    text = shareText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(shareText, OutfitFontFamily),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )

                val consText = "${AppStrings.t("consistency", language)} $consistencyFormatted%"
                Text(
                    text = consText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(consText, OutfitFontFamily),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = consistencyColor,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )

                val lastText = "${AppStrings.t("last", language)} $shortLastDate"
                Text(
                    text = lastText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(lastText, OutfitFontFamily),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f),
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IncomeStreamDetailsSheet(
    stream: IncomeStreamItem,
    periodBadgeLabel: String,
    categories: List<CategoryEntity>,
    accountsById: Map<String, AccountEntity>,
    trendMonths: List<String>,
    currencySymbol: String,
    language: AppLanguage,
    hideBalance: Boolean,
    isDark: Boolean,
    onTransactionClick: (TransactionEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val incomeAccent = semanticIncomeColor(isDark)
    val primaryAccent = MaterialTheme.colorScheme.primary
    val maskedAmount = remember(currencySymbol) { "$currencySymbol••••••" }

    val (iconName, colorHex) = remember(stream.title, categories) {
        resolveIncomeStreamVisual(stream.title, categories)
    }

    val localizedBadge = when (stream.typeBadge) {
        "Monthly" -> if (isBn) "মাসিক" else "Monthly"
        "Regular" -> if (isBn) "নিয়মিত" else "Regular"
        "One-time" -> if (isBn) "এককালীন" else "One-time"
        else -> stream.typeBadge
    }

    val consistencyColor = when {
        stream.consistencyPct >= 65 -> incomeAccent
        stream.consistencyPct >= 35 -> if (isDark) Color(0xFF60A5FA) else Color(0xFF4F46E5)
        else -> if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    }

    val totalStr = if (hideBalance) maskedAmount else CurrencyFormatter.format(stream.totalAmount, currencySymbol, language = language)
    val avgPaymentValue = if (stream.avgPayment > 0.0) stream.avgPayment else if (stream.paymentCount > 0) stream.totalAmount / stream.paymentCount else 0.0
    val avgStr = if (hideBalance) maskedAmount else CurrencyFormatter.format(avgPaymentValue, currencySymbol, language = language)
    val countStr = if (isBn) CurrencyFormatter.convertToBanglaDigits(stream.paymentCount.toString()) else stream.paymentCount.toString()
    val shareStr = String.format(Locale.US, "%.1f", stream.sharePct).let { if (isBn) CurrencyFormatter.convertToBanglaDigits(it) else it } + "%"
    val consistencyStr = (if (isBn) CurrencyFormatter.convertToBanglaDigits(stream.consistencyPct.toString()) else stream.consistencyPct.toString()) + "%"

    val dateTimeFmt = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = BentoCardDefaults.containerColor(isDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = AppSpacing.screenHorizontal)
                .padding(bottom = 20.dp)
                .testTag("income_stream_details_sheet")
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryIcon(
                    iconName = iconName,
                    colorHex = colorHex,
                    size = 44.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stream.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = bilingualFontFamily(stream.title, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = primaryAccent.copy(alpha = if (isDark) 0.18f else 0.10f)
                        ) {
                            Text(
                                text = localizedBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(localizedBadge, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.5.sp,
                                    color = primaryAccent
                                ),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = incomeAccent.copy(alpha = if (isDark) 0.16f else 0.10f)
                        ) {
                            Text(
                                text = periodBadgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(periodBadgeLabel, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.5.sp,
                                    color = incomeAccent,
                                    fontFeatureSettings = "tnum"
                                ),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("income_stream_sheet_close")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = AppStrings.t("close", language),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2x2 Bento KPI Grid with uniform equal heights across both rows
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StreamDetailMetricTile(
                    label = if (isBn) "মোট প্রাপ্তি" else "Total Received",
                    value = totalStr,
                    valueColor = incomeAccent,
                    accent = incomeAccent,
                    isDark = isDark,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                StreamDetailMetricTile(
                    label = if (isBn) "গড় পেমেন্ট" else "Avg per Payment",
                    value = avgStr,
                    subtitle = "$countStr ${AppStrings.t("payments_count", language)}",
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    accent = primaryAccent,
                    isDark = isDark,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StreamDetailMetricTile(
                    label = if (isBn) "মোট আয়ের অংশ" else "Share of Income",
                    value = shareStr,
                    valueColor = primaryAccent,
                    accent = primaryAccent,
                    isDark = isDark,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                StreamDetailMetricTile(
                    label = AppStrings.t("consistency", language),
                    value = consistencyStr,
                    subtitle = "${AppStrings.t("last", language)}: ${stream.lastReceivedDate}",
                    valueColor = consistencyColor,
                    accent = consistencyColor,
                    progressFraction = (stream.consistencyPct / 100f).coerceIn(0f, 1f),
                    isDark = isDark,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            // Compact Monthly Cadence Bar Chart when multiple periods exist
            if (stream.monthlyAmounts.size > 1 && stream.monthlyAmounts.any { it > 0.0 }) {
                Spacer(modifier = Modifier.height(14.dp))
                val cadenceTitle = if (isBn) "পেমেন্ট ধারাবাহিকতা" else "Payment Cadence"
                val maxBar = remember(stream.monthlyAmounts) { stream.monthlyAmounts.maxOrNull() ?: 1.0 }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.30f else 0.42f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = cadenceTitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(cadenceTitle, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        ) {
                            val count = stream.monthlyAmounts.size
                            val gap = 6.dp.toPx()
                            val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4.dp.toPx())
                            stream.monthlyAmounts.forEachIndexed { idx, amt ->
                                val ratio = if (maxBar > 0.0) (amt / maxBar).toFloat().coerceIn(0f, 1f) else 0f
                                val barH = if (amt > 0.0) (size.height * ratio).coerceAtLeast(6.dp.toPx()) else 3.dp.toPx()
                                val x = idx * (barW + gap)
                                val y = size.height - barH
                                drawRoundRect(
                                    color = if (amt > 0.0) incomeAccent else gridPlaceholderColor(isDark),
                                    topLeft = Offset(x, y),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }
                        if (trendMonths.size == stream.monthlyAmounts.size) {
                            Spacer(modifier = Modifier.height(4.dp))
                            val labels = if (trendMonths.size <= 7) {
                                trendMonths
                            } else {
                                val step = (trendMonths.size / 6).coerceAtLeast(2)
                                trendMonths.filterIndexed { i, _ -> i == 0 || i == trendMonths.lastIndex || i % step == 0 }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                labels.forEach { m ->
                                    Text(
                                        text = m,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.50f),
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Transactions Section Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val txHeaderTitle = if (isBn) "লেনদেনের তালিকা" else "Transactions"
                Text(
                    text = txHeaderTitle,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = bilingualFontFamily(txHeaderTitle, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                Surface(
                    shape = CircleShape,
                    color = incomeAccent.copy(alpha = if (isDark) 0.16f else 0.10f)
                ) {
                    Text(
                        text = countStr,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = incomeAccent,
                            fontFeatureSettings = "tnum"
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (stream.transactions.isEmpty()) {
                val emptyTxLabel = if (isBn) "এই উৎসে কোনো লেনদেন নেই" else "No matching transactions found."
                Text(
                    text = emptyTxLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = bilingualFontFamily(emptyTxLabel, OutfitFontFamily),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(stream.transactions, key = { it.id }) { tx ->
                        val accountName = accountsById[tx.accountId]?.name
                        val titleText = tx.title.ifBlank { tx.subcategory.ifBlank { stream.title } }
                        val formattedDate = remember(tx.timestamp) { dateTimeFmt.format(Date(tx.timestamp)) }
                        val txAmountStr = if (hideBalance) {
                            maskedAmount
                        } else {
                            "+${CurrencyFormatter.format(tx.amount, currencySymbol, language = language)}"
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.28f else 0.36f),
                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.20f else 0.30f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onTransactionClick(tx) }
                                .testTag("income_stream_tx_${tx.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(incomeAccent.copy(alpha = if (isDark) 0.16f else 0.11f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Payments,
                                        contentDescription = null,
                                        tint = incomeAccent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    // Line 1: Title + full tabular amount (leaves full width below for account & date)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = titleText,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = bilingualFontFamily(titleText, OutfitFontFamily),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.5.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = txAmountStr,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = bilingualFontFamily(txAmountStr, OutfitFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = incomeAccent,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    // Line 2: Account name cleanly on its own line (zero ellipsis crowding)
                                    if (!accountName.isNullOrBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AccountBalanceWallet,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.48f),
                                                modifier = Modifier.size(11.5.dp)
                                            )
                                            Text(
                                                text = accountName,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = bilingualFontFamily(accountName, OutfitFontFamily),
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.64f)
                                                ),
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    // Line 3: Full date & time cleanly readable across the entire width
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (tx.isRecurring) Icons.Default.Schedule else Icons.Default.CalendarToday,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = formattedDate,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    if (tx.notes.isNotBlank()) {
                                        Text(
                                            text = tx.notes.trim(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(tx.notes, OutfitFontFamily),
                                                fontSize = 10.5.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.48f)
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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

@Composable
private fun StreamDetailMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    accent: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    progressFraction: Float? = null
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = if (isDark) 0.10f else 0.065f),
        border = BorderStroke(0.6.dp, accent.copy(alpha = if (isDark) 0.22f else 0.15f)),
        modifier = modifier.heightIn(min = 86.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.60f)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = bilingualFontFamily(value, OutfitFontFamily),
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = valueColor,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (progressFraction != null || !subtitle.isNullOrBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (progressFraction != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.72f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressFraction.coerceIn(0.04f, 1f))
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(accent)
                            )
                        }
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(subtitle, OutfitFontFamily),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f),
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IncomeDateRangePickerDialog(
    initialStartUtcMillis: Long?,
    initialEndUtcMillis: Long?,
    language: AppLanguage,
    isDark: Boolean,
    onConfirm: (startUtcMillis: Long, endUtcMillis: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val primaryAccent = MaterialTheme.colorScheme.primary
    val dialogContainer = remember(isDark) { BentoCardDefaults.containerColor(isDark) }
    val dateRangePickerState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialStartUtcMillis,
        initialSelectedEndDateMillis = initialEndUtcMillis
    )

    val singleLineHeadline = remember(
        dateRangePickerState.selectedStartDateMillis,
        dateRangePickerState.selectedEndDateMillis,
        isBn
    ) {
        formatPickerRangeHeadline(
            startUtc = dateRangePickerState.selectedStartDateMillis,
            endUtc = dateRangePickerState.selectedEndDateMillis,
            isBn = isBn
        )
    }

    val titleText = AppStrings.t("select_date_range", language)
    val cancelText = AppStrings.t("cancel", language)
    val doneText = AppStrings.t("done", language)

    val pickerColors = DatePickerDefaults.colors(
        containerColor = dialogContainer,
        titleContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
        headlineContentColor = MaterialTheme.colorScheme.onSurface,
        weekdayContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
        subheadContentColor = MaterialTheme.colorScheme.onSurface,
        navigationContentColor = MaterialTheme.colorScheme.onSurface,
        yearContentColor = MaterialTheme.colorScheme.onSurface,
        currentYearContentColor = primaryAccent,
        selectedYearContentColor = Color.White,
        selectedYearContainerColor = primaryAccent,
        dayContentColor = MaterialTheme.colorScheme.onSurface,
        disabledDayContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.30f),
        selectedDayContentColor = Color.White,
        selectedDayContainerColor = primaryAccent,
        todayContentColor = primaryAccent,
        todayDateBorderColor = primaryAccent,
        dayInSelectionRangeContentColor = MaterialTheme.colorScheme.onSurface,
        dayInSelectionRangeContainerColor = primaryAccent.copy(alpha = if (isDark) 0.26f else 0.14f),
        dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.24f else 0.36f)
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        colors = DatePickerDefaults.colors(containerColor = dialogContainer),
        tonalElevation = 0.dp,
        confirmButton = {
            Button(
                onClick = {
                    val sUtc = dateRangePickerState.selectedStartDateMillis
                    val eUtc = dateRangePickerState.selectedEndDateMillis ?: sUtc
                    if (sUtc != null && eUtc != null) {
                        onConfirm(minOf(sUtc, eUtc), maxOf(sUtc, eUtc))
                    }
                },
                enabled = dateRangePickerState.selectedStartDateMillis != null,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryAccent,
                    contentColor = Color.White,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                modifier = Modifier
                    .padding(end = 8.dp, bottom = 6.dp)
                    .heightIn(min = 44.dp)
                    .testTag("income_date_picker_done")
            ) {
                Text(
                    text = doneText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = bilingualFontFamily(doneText, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .heightIn(min = 44.dp)
                    .testTag("income_date_picker_cancel")
            ) {
                Text(
                    text = cancelText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = bilingualFontFamily(cancelText, OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                    )
                )
            }
        }
    ) {
        DateRangePicker(
            state = dateRangePickerState,
            colors = pickerColors,
            showModeToggle = false,
            title = {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = bilingualFontFamily(titleText, OutfitFontFamily),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = if (isBn) 0.sp else 0.4.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
                    ),
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp)
                )
            },
            headline = {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = primaryAccent.copy(alpha = if (isDark) 0.16f else 0.09f),
                    border = BorderStroke(0.75.dp, primaryAccent.copy(alpha = if (isDark) 0.34f else 0.22f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            tint = primaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = singleLineHeadline,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = bilingualFontFamily(singleLineHeadline, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(430.dp)
        )
    }
}

private fun formatPickerRangeHeadline(
    startUtc: Long?,
    endUtc: Long?,
    isBn: Boolean
): String {
    val utc = TimeZone.getTimeZone("UTC")
    val shortFmt = SimpleDateFormat("MMM d", Locale.US).apply { timeZone = utc }
    val yearFmt = SimpleDateFormat("MMM d, yyyy", Locale.US).apply { timeZone = utc }
    val compactYearFmt = SimpleDateFormat("MMM d, yy", Locale.US).apply { timeZone = utc }

    return when {
        startUtc == null && endUtc == null -> {
            if (isBn) "শুরু – শেষ তারিখ" else "Start date – End date"
        }
        startUtc != null && endUtc == null -> {
            val startStr = shortFmt.format(Date(startUtc))
            val endPlaceholder = if (isBn) "শেষ তারিখ" else "End date"
            "$startStr – $endPlaceholder"
        }
        startUtc != null && endUtc != null -> {
            val minUtc = minOf(startUtc, endUtc)
            val maxUtc = maxOf(startUtc, endUtc)
            val sCal = Calendar.getInstance(utc).apply { timeInMillis = minUtc }
            val eCal = Calendar.getInstance(utc).apply { timeInMillis = maxUtc }
            val sameYear = sCal.get(Calendar.YEAR) == eCal.get(Calendar.YEAR)
            val sameDay = sameYear && sCal.get(Calendar.DAY_OF_YEAR) == eCal.get(Calendar.DAY_OF_YEAR)
            when {
                sameDay -> yearFmt.format(Date(minUtc))
                sameYear -> "${shortFmt.format(Date(minUtc))} – ${yearFmt.format(Date(maxUtc))}"
                else -> "${compactYearFmt.format(Date(minUtc))} – ${compactYearFmt.format(Date(maxUtc))}"
            }
        }
        else -> if (isBn) "শুরু – শেষ তারিখ" else "Start date – End date"
    }
}

private fun gridPlaceholderColor(isDark: Boolean): Color =
    if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF0F172A).copy(alpha = 0.10f)

internal fun resolveIncomeStreamVisual(
    title: String,
    categories: List<CategoryEntity>
): Pair<String, String> {
    val trimmed = title.trim()
    val matched = categories.firstOrNull {
        it.name.equals(trimmed, ignoreCase = true) ||
            (it.nameBn.isNotBlank() && it.nameBn.equals(trimmed, ignoreCase = true))
    }
    if (matched != null && matched.iconName.isNotBlank() && matched.colorHex.isNotBlank()) {
        return matched.iconName to matched.colorHex
    }

    val lower = trimmed.lowercase(Locale.US)
    return when {
        lower.contains("salary") || lower.contains("বেতন") -> "payments" to "#10B981"
        lower.contains("bonus") || lower.contains("বোনাস") -> "savings" to "#059669"
        lower.contains("business") || lower.contains("ব্যবসা") -> "trending_up" to "#4F46E5"
        lower.contains("debt") || lower.contains("collection") || lower.contains("ঋণ") -> "groups" to "#0D9488"
        lower.contains("ride") || lower.contains("uber") || lower.contains("pathao") || lower.contains("car") -> "local_taxi" to "#0284C7"
        lower.contains("adjust") -> "sync" to "#6366F1"
        lower.contains("gift") || lower.contains("উপহার") -> "card_giftcard" to "#EC4899"
        lower.contains("freelance") || lower.contains("work") -> "work" to "#7C3AED"
        lower.contains("rent") || lower.contains("house") -> "home" to "#0891B2"
        lower.contains("other") || lower.contains("অন্যান্য") -> "account_balance_wallet" to "#14B8A6"
        else -> "payments" to "#10B981"
    }
}

private fun formatShortStreamDate(timestamp: Long): String {
    val nowYear = Calendar.getInstance().get(Calendar.YEAR)
    val txCal = Calendar.getInstance().apply { timeInMillis = timestamp }
    val fmt = if (txCal.get(Calendar.YEAR) == nowYear) {
        SimpleDateFormat("MMM d", Locale.US)
    } else {
        SimpleDateFormat("MMM d, yy", Locale.US)
    }
    return fmt.format(Date(timestamp))
}
