package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.model.AppLanguage
import com.example.ui.components.CalculatorEvaluator
import com.example.ui.components.CalculatorKeypad
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.AppHaptics
import com.example.ui.util.CurrencyFormatter
import kotlin.math.roundToInt

private val BillingCycleQuickDays = listOf(1, 5, 10, 15, 20, 25, 28, 29, 30, 31)

@Composable
internal fun BillingCycleSheetOverlay(
    initialUseCustom: Boolean,
    initialStartDay: Int,
    language: AppLanguage,
    isDark: Boolean,
    hapticsEnabled: Boolean,
    onSave: (useCustom: Boolean, startDay: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val isBangla = language == AppLanguage.BANGLA

    var draftUseCustom by remember(initialUseCustom) { mutableStateOf(initialUseCustom) }
    var draftStartDay by remember(initialStartDay) {
        mutableIntStateOf(initialStartDay.coerceIn(1, 31))
    }
    var showDayCalculator by remember { mutableStateOf(false) }
    var calculatorExpression by remember { mutableStateOf("") }

    fun localizeDigits(raw: String): String =
        if (isBangla) CurrencyFormatter.convertToBanglaDigits(raw) else raw

    fun applyCalculatorDay(evaluatedValue: Double) {
        val rounded = evaluatedValue.roundToInt()
        if (rounded > 0) {
            draftStartDay = rounded.coerceIn(1, 31)
        }
        showDayCalculator = false
    }

    // Smart Back Priority: close in-app calculator first, then dismiss sheet
    BackHandler(enabled = true) {
        if (showDayCalculator) {
            val evaluated = CalculatorEvaluator.evaluate(calculatorExpression)
            if (evaluated > 0.0) {
                draftStartDay = evaluated.roundToInt().coerceIn(1, 31)
            }
            showDayCalculator = false
        } else {
            onDismiss()
        }
    }

    val surfaceBg = if (isDark) MaterialTheme.colorScheme.surface else Color.White
    val textPrimary = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardBgUnselected = if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)
    val accent = MaterialTheme.colorScheme.primary
    val cardBgSelected = if (isDark) accent.copy(alpha = 0.16f) else accent.copy(alpha = 0.08f)
    val borderUnselected = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    val previewEffectiveDay = if (draftUseCustom) draftStartDay.coerceIn(1, 31) else 1
    val activePeriodPreview = remember(previewEffectiveDay) {
        val (anchorY, anchorM) = FinancialIntegrityValidator.resolveActiveBillingCycleAnchor(previewEffectiveDay)
        FinancialIntegrityValidator.getBillingCyclePeriod(anchorY, anchorM, previewEffectiveDay)
    }
    val activeRangeText = remember(activePeriodPreview, isBangla) {
        FinancialIntegrityValidator.formatBillingCycleRange(
            period = activePeriodPreview,
            isBangla = isBangla,
            includeYear = true
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isDark) 0.60f else 0.42f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (showDayCalculator) {
                    showDayCalculator = false
                } else {
                    onDismiss()
                }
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
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 10.dp)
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
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = bilingualFontFamily(titleText, OutfitFontFamily),
                            color = textPrimary
                        )
                        val subtitleText = if (isBangla) {
                            "বাজেট ও রুল প্ল্যানারের হিসাবের সময়কাল"
                        } else {
                            "Synced across budgets & Rule planner"
                        }
                        Text(
                            text = subtitleText,
                            fontSize = 12.5.sp,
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
                            .size(38.dp)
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

                Spacer(modifier = Modifier.height(14.dp))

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
                        showDayCalculator = false
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Mode Option 2: Custom Cycle Start Day
                BillingCycleModeOptionCard(
                    icon = Icons.Default.DateRange,
                    title = if (isBangla) "কাস্টম সাইকেল" else "Custom",
                    subtitle = if (isBangla) {
                        "প্রতি মাসের ${localizeDigits(draftStartDay.toString())} তারিখ থেকে শুরু"
                    } else {
                        "Starts on Day $draftStartDay each month"
                    },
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
                        if (draftStartDay <= 1) {
                            draftStartDay = 25
                        }
                    }
                )

                // Custom Day Picker + In-app Calculator entry
                AnimatedVisibility(
                    visible = draftUseCustom,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardBgUnselected,
                            border = BorderStroke(1.dp, borderUnselected),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                val startDayHeader = if (isBangla) "সাইকেল শুরুর দিন (১–৩১)" else "Cycle start day (1–31)"
                                Text(
                                    text = startDayHeader,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = bilingualFontFamily(startDayHeader, OutfitFontFamily),
                                    color = textSecondary
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Decrement circular button
                                    Surface(
                                        onClick = {
                                            AppHaptics.performTap(view, hapticsEnabled)
                                            draftStartDay = if (draftStartDay <= 1) 31 else draftStartDay - 1
                                        },
                                        shape = CircleShape,
                                        color = if (isDark) Color(0xFF283548) else Color.White,
                                        border = BorderStroke(1.dp, borderUnselected),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("billing_cycle_day_minus")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Remove,
                                                contentDescription = "Previous day",
                                                tint = textPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    // Tappable day display opening in-app CalculatorKeypad
                                    Surface(
                                        onClick = {
                                            AppHaptics.performTap(view, hapticsEnabled)
                                            calculatorExpression = draftStartDay.toString()
                                            showDayCalculator = true
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isDark) accent.copy(alpha = 0.14f) else Color.White,
                                        border = BorderStroke(1.3.dp, accent.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("billing_cycle_day_input_trigger")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            val dayDisplay = if (isBangla) {
                                                "${localizeDigits(draftStartDay.toString())} তারিখ"
                                            } else {
                                                "Day $draftStartDay"
                                            }
                                            Text(
                                                text = dayDisplay,
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = bilingualFontFamily(dayDisplay, OutfitFontFamily),
                                                color = accent,
                                                maxLines = 1
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = if (isBangla) "দিন লিখুন" else "Enter day",
                                                tint = accent.copy(alpha = 0.85f),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }

                                    // Increment circular button
                                    Surface(
                                        onClick = {
                                            AppHaptics.performTap(view, hapticsEnabled)
                                            draftStartDay = if (draftStartDay >= 31) 1 else draftStartDay + 1
                                        },
                                        shape = CircleShape,
                                        color = if (isDark) Color(0xFF283548) else Color.White,
                                        border = BorderStroke(1.dp, borderUnselected),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("billing_cycle_day_plus")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Next day",
                                                tint = textPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Quick-pick day chips
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    contentPadding = PaddingValues(horizontal = 1.dp)
                                ) {
                                    items(BillingCycleQuickDays, key = { it }) { quickDay ->
                                        val isPicked = draftStartDay == quickDay
                                        val label = localizeDigits(quickDay.toString())
                                        Surface(
                                            onClick = {
                                                AppHaptics.performTap(view, hapticsEnabled)
                                                draftStartDay = quickDay
                                            },
                                            shape = CircleShape,
                                            color = if (isPicked) accent else (if (isDark) Color(0xFF283548) else Color.White),
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = if (isPicked) accent else borderUnselected
                                            ),
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("billing_cycle_quick_day_$quickDay")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = label,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                                    fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                                                    color = if (isPicked) Color.White else textPrimary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                if (draftStartDay >= 29) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    val clampNote = if (isBangla) {
                                        "ছোট মাসে (যেমন ফেব্রু) স্বয়ংক্রিয়ভাবে মাসের শেষ দিন ধরা হবে।"
                                    } else {
                                        "Shorter months (like Feb) automatically use the month's last day."
                                    }
                                    Text(
                                        text = clampNote,
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp,
                                        fontFamily = bilingualFontFamily(clampNote, OutfitFontFamily),
                                        color = textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Active cycle preview strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) accent.copy(alpha = 0.12f) else accent.copy(alpha = 0.07f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val previewLabel = if (isBangla) "চলতি সাইকেল" else "Active cycle"
                        Text(
                            text = previewLabel,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = bilingualFontFamily(previewLabel, OutfitFontFamily),
                            color = textSecondary
                        )
                        Text(
                            text = activeRangeText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = bilingualFontFamily(activeRangeText, OutfitFontFamily),
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Save CTA
                Button(
                    onClick = {
                        AppHaptics.performTap(view, hapticsEnabled)
                        val normalizedDay = if (draftUseCustom) draftStartDay.coerceIn(1, 31) else 1
                        onSave(draftUseCustom, normalizedDay)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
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

                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        // In-app Calculator Keypad overlay for manual start-day input (1-31)
        AnimatedVisibility(
            visible = showDayCalculator,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            CalculatorKeypad(
                expression = calculatorExpression,
                onExpressionChange = { next ->
                    calculatorExpression = next
                },
                onDone = { evaluated ->
                    applyCalculatorDay(evaluated)
                },
                onDismiss = {
                    showDayCalculator = false
                },
                language = language,
                currencySymbol = ""
            )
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
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (selected) 0.18f else 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    fontFamily = bilingualFontFamily(title, OutfitFontFamily),
                    color = if (selected) accent else textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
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
