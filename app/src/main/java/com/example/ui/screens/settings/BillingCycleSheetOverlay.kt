package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.backup.FinancialIntegrityValidator
import com.example.ui.components.rememberMotionEnabled
import com.example.data.model.AppLanguage
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.AppHaptics
import com.example.ui.util.CurrencyFormatter
import kotlinx.coroutines.launch

private val AllMonthDays = (1..31).toList()

private enum class BillingCycleLengthOption(
    val durationDays: Int,
    val labelEn: String,
    val labelBn: String
) {
    ONE_MONTH(0, "1 Month", "১ মাস"),
    SEVEN_DAYS(7, "7 days", "৭ দিন"),
    FOURTEEN_DAYS(14, "14 days", "১৪ দিন"),
    CUSTOM_END(-1, "Custom", "কাস্টম")
}

@Composable
internal fun BillingCycleSheetOverlay(
    initialUseCustom: Boolean,
    initialStartDay: Int,
    initialDurationDays: Int = 0,
    initialEndDay: Int = 0,
    language: AppLanguage,
    isDark: Boolean,
    hapticsEnabled: Boolean,
    onSave: (useCustom: Boolean, startDay: Int, durationDays: Int, endDay: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val isBangla = language == AppLanguage.BANGLA

    var draftUseCustom by remember(initialUseCustom) { mutableStateOf(initialUseCustom) }
    var draftStartDay by remember(initialStartDay) {
        mutableIntStateOf(initialStartDay.coerceIn(1, 31))
    }
    var draftLengthOption by remember(initialDurationDays, initialEndDay) {
        mutableStateOf(
            when {
                initialEndDay in 1..31 -> BillingCycleLengthOption.CUSTOM_END
                initialDurationDays == 7 -> BillingCycleLengthOption.SEVEN_DAYS
                initialDurationDays == 14 -> BillingCycleLengthOption.FOURTEEN_DAYS
                else -> BillingCycleLengthOption.ONE_MONTH
            }
        )
    }
    var draftEndDay by remember(initialEndDay, initialStartDay) {
        mutableIntStateOf(
            if (initialEndDay in 1..31) initialEndDay
            else ((initialStartDay.coerceIn(1, 31) + 5) % 31) + 1
        )
    }

    val startDaysListState = rememberLazyListState()
    val endDaysListState = rememberLazyListState()

    // Keep the currently selected day smoothly centered/visible in each horizontal 1..31 strip
    LaunchedEffect(draftUseCustom, draftStartDay) {
        if (draftUseCustom) {
            val targetIdx = (draftStartDay - 3).coerceIn(0, AllMonthDays.lastIndex)
            startDaysListState.animateScrollToItem(targetIdx)
        }
    }
    LaunchedEffect(draftUseCustom, draftLengthOption, draftEndDay) {
        if (draftUseCustom && draftLengthOption == BillingCycleLengthOption.CUSTOM_END) {
            val targetIdx = (draftEndDay - 3).coerceIn(0, AllMonthDays.lastIndex)
            endDaysListState.animateScrollToItem(targetIdx)
        }
    }

    fun localizeDigits(raw: String): String =
        if (isBangla) CurrencyFormatter.convertToBanglaDigits(raw) else raw

    BackHandler(enabled = true) {
        onDismiss()
    }

    val surfaceBg = if (isDark) MaterialTheme.colorScheme.surface else Color.White
    val textPrimary = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardBgUnselected = if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)
    val accent = MaterialTheme.colorScheme.primary
    val cardBgSelected = if (isDark) accent.copy(alpha = 0.16f) else accent.copy(alpha = 0.08f)
    val borderUnselected = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    val previewEffectiveDay = if (draftUseCustom) draftStartDay.coerceIn(1, 31) else 1
    val previewDurationDays = if (draftUseCustom && draftLengthOption.durationDays > 0) {
        draftLengthOption.durationDays
    } else {
        0
    }
    val previewEndDay = if (draftUseCustom && draftLengthOption == BillingCycleLengthOption.CUSTOM_END) {
        draftEndDay.coerceIn(1, 31)
    } else {
        0
    }

    val activePeriodPreview = remember(previewEffectiveDay, previewDurationDays, previewEndDay) {
        val (anchorY, anchorM) = FinancialIntegrityValidator.resolveActiveBillingCycleAnchor(previewEffectiveDay)
        FinancialIntegrityValidator.getBillingCyclePeriod(
            anchorYear = anchorY,
            anchorMonthZeroBased = anchorM,
            billingCycleStartDay = previewEffectiveDay,
            cycleDurationDays = previewDurationDays,
            cycleEndDay = previewEndDay
        )
    }
    val activeRangeText = remember(activePeriodPreview, isBangla) {
        FinancialIntegrityValidator.formatBillingCycleRange(
            period = activePeriodPreview,
            isBangla = isBangla,
            includeYear = true
        )
    }
    val dayCountBadge = remember(activePeriodPreview.totalDays, isBangla) {
        val d = activePeriodPreview.totalDays
        if (isBangla) {
            "${CurrencyFormatter.convertToBanglaDigits(d.toString())} দিন"
        } else {
            if (d == 1) "1 day" else "$d days"
        }
    }

    val customCardSubtitle = remember(draftStartDay, draftLengthOption, draftEndDay, isBangla) {
        when (draftLengthOption) {
            BillingCycleLengthOption.ONE_MONTH -> if (isBangla) {
                "প্রতি মাসের ${localizeDigits(draftStartDay.toString())} তারিখ থেকে ১ মাস"
            } else {
                "Day $draftStartDay each month · 1 Month"
            }
            BillingCycleLengthOption.CUSTOM_END -> if (isBangla) {
                "${localizeDigits(draftStartDay.toString())} তারিখ থেকে ${localizeDigits(draftEndDay.toString())} তারিখ"
            } else {
                "Day $draftStartDay to Day $draftEndDay"
            }
            else -> if (isBangla) {
                "${localizeDigits(draftStartDay.toString())} তারিখ থেকে · ${draftLengthOption.labelBn}"
            } else {
                "From Day $draftStartDay · ${draftLengthOption.labelEn}"
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isDark) 0.60f else 0.42f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                onDismiss()
            }
            .testTag("billing_cycle_sheet_overlay")
    ) {
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* consume touches on sheet body */ },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = surfaceBg,
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 8.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1))
                )

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val titleText = if (isBangla) "বিলিং সাইকেল" else "Billing cycle"
                        Text(
                            text = titleText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = bilingualFontFamily(titleText, OutfitFontFamily),
                            color = textPrimary
                        )
                        val subtitleText = if (isBangla) {
                            "বাজেট ও রুল প্ল্যানারের হিসাবের সময়কাল"
                        } else {
                            "Synced across budgets & Rule planner"
                        }
                        Text(
                            text = subtitleText,
                            fontSize = 12.sp,
                            fontFamily = bilingualFontFamily(subtitleText, OutfitFontFamily),
                            color = textSecondary
                        )
                    }

                    Surface(
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            onDismiss()
                        },
                        shape = CircleShape,
                        color = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                        border = BorderStroke(1.dp, borderUnselected),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .testTag("btn_close_billing_cycle_sheet")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Mode Option 1: Calendar Month
                BillingCycleModeOptionCard(
                    icon = Icons.Default.CalendarMonth,
                    title = if (isBangla) "ক্যালেন্ডার মাস" else "Calendar Month",
                    subtitle = if (isBangla) "১ তারিখ থেকে মাসের শেষ দিন" else "1st to end of month",
                    selected = !draftUseCustom,
                    accent = accent,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    cardBg = if (!draftUseCustom) cardBgSelected else cardBgUnselected,
                    borderColor = if (!draftUseCustom) accent else borderUnselected,
                    testTag = "billing_cycle_option_calendar",
                    onClick = {
                        AppHaptics.performTap(view, hapticsEnabled)
                        draftUseCustom = false
                    }
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Mode Option 2: Custom
                BillingCycleModeOptionCard(
                    icon = Icons.Default.DateRange,
                    title = if (isBangla) "কাস্টম সাইকেল" else "Custom",
                    subtitle = customCardSubtitle,
                    selected = draftUseCustom,
                    accent = accent,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    cardBg = if (draftUseCustom) cardBgSelected else cardBgUnselected,
                    borderColor = if (draftUseCustom) accent else borderUnselected,
                    testTag = "billing_cycle_option_custom",
                    onClick = {
                        AppHaptics.performTap(view, hapticsEnabled)
                        draftUseCustom = true
                        if (draftStartDay <= 1 && draftLengthOption == BillingCycleLengthOption.ONE_MONTH) {
                            draftStartDay = 25
                        }
                    }
                )

                // Compact Custom Controls: Start Day Stepper + 1..31 Scroll Strip + Single-Line Duration + Conditional End Day
                val sheetMotionEnabled = rememberMotionEnabled()
                AnimatedVisibility(
                    visible = draftUseCustom,
                    enter = if (sheetMotionEnabled) {
                        expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180))
                    } else {
                        EnterTransition.None
                    },
                    exit = if (sheetMotionEnabled) {
                        shrinkVertically(tween(190, easing = FastOutSlowInEasing)) + fadeOut(tween(160))
                    } else {
                        ExitTransition.None
                    }
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBgUnselected,
                        border = BorderStroke(1.dp, borderUnselected),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            // 1. Cycle Start Day (compact stepper + horizontal 1..31 strip; no grid expansion)
                            val startDayHeader = if (isBangla) "সাইকেল শুরুর দিন (১–৩১)" else "Cycle start day (1–31)"
                            Text(
                                text = startDayHeader,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = bilingualFontFamily(startDayHeader, OutfitFontFamily),
                                color = textSecondary
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            CompactDayStepperRow(
                                day = draftStartDay,
                                isBangla = isBangla,
                                isDark = isDark,
                                accent = accent,
                                textPrimary = textPrimary,
                                borderUnselected = borderUnselected,
                                minusTestTag = "billing_cycle_day_minus",
                                chipTestTag = "billing_cycle_day_input_trigger",
                                plusTestTag = "billing_cycle_day_plus",
                                onMinus = {
                                    AppHaptics.performTap(view, hapticsEnabled)
                                    draftStartDay = if (draftStartDay <= 1) 31 else draftStartDay - 1
                                },
                                onPlus = {
                                    AppHaptics.performTap(view, hapticsEnabled)
                                    draftStartDay = if (draftStartDay >= 31) 1 else draftStartDay + 1
                                },
                                onCenterClick = {
                                    AppHaptics.performTap(view, hapticsEnabled)
                                    scope.launch {
                                        val targetIdx = (draftStartDay - 3).coerceIn(0, AllMonthDays.lastIndex)
                                        startDaysListState.animateScrollToItem(targetIdx)
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            HorizontalDayStrip(
                                listState = startDaysListState,
                                selectedDay = draftStartDay,
                                isBangla = isBangla,
                                isDark = isDark,
                                accent = accent,
                                textPrimary = textPrimary,
                                borderUnselected = borderUnselected,
                                testTagPrefix = "billing_cycle_quick_day",
                                onSelectDay = { picked ->
                                    AppHaptics.performTap(view, hapticsEnabled)
                                    draftStartDay = picked
                                }
                            )

                            if (draftStartDay >= 29) {
                                val clampNote = if (isBangla) {
                                    "ছোট মাসে (যেমন ফেব্রু) মাসের শেষ দিন ধরা হবে।"
                                } else {
                                    "Shorter months (like Feb) use the month's last day."
                                }
                                Text(
                                    text = clampNote,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    fontFamily = bilingualFontFamily(clampNote, OutfitFontFamily),
                                    color = textSecondary,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = borderUnselected.copy(alpha = 0.7f), thickness = 1.dp)
                            Spacer(modifier = Modifier.height(8.dp))

                            // 2. Single-Line Cycle Duration Row (1 Month / 7 days / 14 days / Custom)
                            val durationHeader = if (isBangla) "সাইকেলের সময়কাল" else "Cycle duration"
                            Text(
                                text = durationHeader,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = bilingualFontFamily(durationHeader, OutfitFontFamily),
                                color = textSecondary
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BillingCycleLengthOption.entries.forEach { option ->
                                    val isSelected = draftLengthOption == option
                                    val label = if (isBangla) option.labelBn else option.labelEn
                                    Surface(
                                        onClick = {
                                            AppHaptics.performTap(view, hapticsEnabled)
                                            if (option == BillingCycleLengthOption.CUSTOM_END &&
                                                draftLengthOption != BillingCycleLengthOption.CUSTOM_END
                                            ) {
                                                draftEndDay = ((draftStartDay + 5) % 31) + 1
                                            }
                                            draftLengthOption = option
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) accent else (if (isDark) Color(0xFF283548) else Color.White),
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (isSelected) accent else borderUnselected
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .testTag("billing_cycle_duration_${option.name.lowercase()}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                                                color = if (isSelected) Color.White else textPrimary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            // 3. Conditional Cycle End Day (ONLY shown when Custom is selected)
                            AnimatedVisibility(
                                visible = draftLengthOption == BillingCycleLengthOption.CUSTOM_END,
                                enter = if (sheetMotionEnabled) {
                                    expandVertically(tween(200, easing = FastOutSlowInEasing)) + fadeIn(tween(180))
                                } else {
                                    EnterTransition.None
                                },
                                exit = if (sheetMotionEnabled) {
                                    shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(160))
                                } else {
                                    ExitTransition.None
                                }
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    HorizontalDivider(color = borderUnselected.copy(alpha = 0.7f), thickness = 1.dp)
                                    Spacer(modifier = Modifier.height(8.dp))

                                    val endDayHeader = if (isBangla) "শেষ দিন (১–৩১)" else "Cycle end day (1–31)"
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = endDayHeader,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = bilingualFontFamily(endDayHeader, OutfitFontFamily),
                                            color = textSecondary
                                        )
                                        if (draftEndDay < draftStartDay) {
                                            val nextMonthHint = if (isBangla) "পরের মাসে শেষ হবে" else "Ends next month"
                                            Text(
                                                text = nextMonthHint,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFamily = bilingualFontFamily(nextMonthHint, OutfitFontFamily),
                                                color = accent
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    CompactDayStepperRow(
                                        day = draftEndDay,
                                        isBangla = isBangla,
                                        isDark = isDark,
                                        accent = accent,
                                        textPrimary = textPrimary,
                                        borderUnselected = borderUnselected,
                                        minusTestTag = "billing_cycle_end_day_minus",
                                        chipTestTag = "billing_cycle_end_day_input_trigger",
                                        plusTestTag = "billing_cycle_end_day_plus",
                                        onMinus = {
                                            AppHaptics.performTap(view, hapticsEnabled)
                                            draftEndDay = if (draftEndDay <= 1) 31 else draftEndDay - 1
                                        },
                                        onPlus = {
                                            AppHaptics.performTap(view, hapticsEnabled)
                                            draftEndDay = if (draftEndDay >= 31) 1 else draftEndDay + 1
                                        },
                                        onCenterClick = {
                                            AppHaptics.performTap(view, hapticsEnabled)
                                            scope.launch {
                                                val targetIdx = (draftEndDay - 3).coerceIn(0, AllMonthDays.lastIndex)
                                                endDaysListState.animateScrollToItem(targetIdx)
                                            }
                                        }
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    HorizontalDayStrip(
                                        listState = endDaysListState,
                                        selectedDay = draftEndDay,
                                        isBangla = isBangla,
                                        isDark = isDark,
                                        accent = accent,
                                        textPrimary = textPrimary,
                                        borderUnselected = borderUnselected,
                                        testTagPrefix = "billing_cycle_end_quick_day",
                                        onSelectDay = { picked ->
                                            AppHaptics.performTap(view, hapticsEnabled)
                                            draftEndDay = picked
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Active cycle live preview strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) accent.copy(alpha = 0.12f) else accent.copy(alpha = 0.07f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.padding(end = 8.dp)) {
                            val previewLabel = if (isBangla) "চলতি সাইকেল" else "Active cycle"
                            Text(
                                text = previewLabel,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = bilingualFontFamily(previewLabel, OutfitFontFamily),
                                color = textSecondary
                            )
                            Text(
                                text = dayCountBadge,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = bilingualFontFamily(dayCountBadge, OutfitFontFamily),
                                color = accent.copy(alpha = 0.85f)
                            )
                        }
                        Text(
                            text = activeRangeText,
                            fontSize = 12.8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = bilingualFontFamily(activeRangeText, OutfitFontFamily),
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Save CTA
                Button(
                    onClick = {
                        AppHaptics.performTap(view, hapticsEnabled)
                        val normalizedDay = if (draftUseCustom) draftStartDay.coerceIn(1, 31) else 1
                        val normalizedEndDay = if (draftUseCustom && draftLengthOption == BillingCycleLengthOption.CUSTOM_END) {
                            draftEndDay.coerceIn(1, 31)
                        } else {
                            0
                        }
                        val normalizedDuration = if (draftUseCustom && draftLengthOption.durationDays > 0) {
                            draftLengthOption.durationDays
                        } else {
                            0
                        }
                        onSave(draftUseCustom, normalizedDay, normalizedDuration, normalizedEndDay)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_save_billing_cycle")
                ) {
                    val saveLabel = if (isBangla) "সংরক্ষণ করুন" else "Save Billing Cycle"
                    Text(
                        text = saveLabel,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = bilingualFontFamily(saveLabel, OutfitFontFamily)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun CompactDayStepperRow(
    day: Int,
    isBangla: Boolean,
    isDark: Boolean,
    accent: Color,
    textPrimary: Color,
    borderUnselected: Color,
    minusTestTag: String,
    chipTestTag: String,
    plusTestTag: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onCenterClick: () -> Unit
) {
    val dayDisplay = if (isBangla) {
        "${CurrencyFormatter.convertToBanglaDigits(day.toString())} তারিখ"
    } else {
        "Day $day"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = onMinus,
            shape = CircleShape,
            color = if (isDark) Color(0xFF283548) else Color.White,
            border = BorderStroke(1.dp, borderUnselected),
            modifier = Modifier
                .size(48.dp)
                .testTag(minusTestTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "Previous day",
                    tint = textPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Surface(
            onClick = onCenterClick,
            shape = RoundedCornerShape(13.dp),
            color = if (isDark) accent.copy(alpha = 0.14f) else Color.White,
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag(chipTestTag)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = dayDisplay,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = bilingualFontFamily(dayDisplay, OutfitFontFamily),
                    color = accent,
                    maxLines = 1
                )
            }
        }

        Surface(
            onClick = onPlus,
            shape = CircleShape,
            color = if (isDark) Color(0xFF283548) else Color.White,
            border = BorderStroke(1.dp, borderUnselected),
            modifier = Modifier
                .size(48.dp)
                .testTag(plusTestTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Next day",
                    tint = textPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun HorizontalDayStrip(
    listState: androidx.compose.foundation.lazy.LazyListState,
    selectedDay: Int,
    isBangla: Boolean,
    isDark: Boolean,
    accent: Color,
    textPrimary: Color,
    borderUnselected: Color,
    testTagPrefix: String,
    onSelectDay: (Int) -> Unit
) {
    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = PaddingValues(horizontal = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(AllMonthDays, key = { it }) { day ->
            val isPicked = selectedDay == day
            val label = if (isBangla) {
                CurrencyFormatter.convertToBanglaDigits(day.toString())
            } else {
                day.toString()
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onSelectDay(day) }
                    .testTag("${testTagPrefix}_$day"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isPicked) accent else (if (isDark) Color(0xFF283548) else Color.White),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isPicked) accent else borderUnselected
                    ),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            fontSize = 12.5.sp,
                            fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                            color = if (isPicked) Color.White else textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BillingCycleModeOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    textPrimary: Color,
    textSecondary: Color,
    cardBg: Color,
    borderColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        color = cardBg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (selected) 0.18f else 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    fontFamily = bilingualFontFamily(title, OutfitFontFamily),
                    color = if (selected) accent else textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    fontFamily = bilingualFontFamily(subtitle, OutfitFontFamily),
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = accent,
                    unselectedColor = textSecondary
                ),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
